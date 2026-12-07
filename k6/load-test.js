// k6 load test for the HTTP server.
//
//   k6 run k6/load-test.js                                  # default load (fits the 10-thread pool)
//   k6 run -e PROFILE=stress k6/load-test.js                # 30 concurrent clients
//   k6 run -e BASE_URL=http://localhost:18080 k6/load-test.js
//
// Scenarios:
//   edge_cases - one pass over the error paths (traversal, 404, 405, 413) at startup
//   browse     - clients repeatedly loading the home page and a text file
//   upload     - binary upload followed by a download, checking the bytes come back identical
//
// Uploaded files are named k6-*.txt / k6-upload-vu<N>.bin and written to the server's files/ folder.
// Each VU overwrites its own file, so the number of files stays small.

import http from 'k6/http';
import { check, sleep } from 'k6';
import crypto from 'k6/crypto';
import { Rate } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const PROFILE = __ENV.PROFILE || 'load';
const UPLOAD_KB = Number(__ENV.UPLOAD_KB || 64);

// Fraction of requests that reused an existing TCP connection (keep-alive working).
const connectionReused = new Rate('connection_reused');

// The server has a fixed pool of 10 threads, and each open keep-alive connection holds
// one thread until it has been idle for 5 s. The default profile therefore stays at
// <= 10 concurrent clients in total; the stress profile goes past that on purpose.
const profiles = {
  load: { browseVUs: 5, uploadRate: 10, uploadMaxVUs: 3, hold: '30s' },
  stress: { browseVUs: 30, uploadRate: 20, uploadMaxVUs: 10, hold: '30s' },
};
const p = profiles[PROFILE];
if (!p) throw new Error(`Unknown PROFILE "${PROFILE}", use one of: ${Object.keys(profiles).join(', ')}`);

export const options = {
  scenarios: {
    edge_cases: {
      executor: 'per-vu-iterations',
      exec: 'edgeCases',
      vus: 1,
      iterations: 1,
    },
    browse: {
      executor: 'ramping-vus',
      exec: 'browse',
      startVUs: 0,
      stages: [
        { duration: '10s', target: p.browseVUs },
        { duration: p.hold, target: p.browseVUs },
        { duration: '5s', target: 0 },
      ],
      gracefulRampDown: '5s',
    },
    upload: {
      executor: 'constant-arrival-rate',
      exec: 'upload',
      rate: p.uploadRate,
      timeUnit: '1s',
      duration: '40s', // ends with browse's hold stage, before its ramp-down
      preAllocatedVUs: p.uploadMaxVUs,
      maxVUs: p.uploadMaxVUs,
    },
  },
  thresholds: {
    checks: ['rate>0.99'],
    http_req_failed: ['rate<0.01'],
    'http_req_duration{scenario:browse}': ['p(95)<100'],
    'http_req_duration{scenario:upload}': ['p(95)<300'],
    connection_reused: ['rate>0.9'],
  },
};

// Don't let a stuck request hang the whole run (k6's default is 60 s).
const TIMEOUT = '10s';

function track(res) {
  connectionReused.add(res.timings.connecting === 0);
  return res;
}

function randomBytes(n) {
  const bytes = new Uint8Array(n);
  for (let i = 0; i < n; i++) bytes[i] = Math.floor(Math.random() * 256);
  return bytes;
}

// Compare via SHA-256: k6 hashes natively in Go, while a JS loop over 64 KB takes ~100 ms
// and would make k6 itself the bottleneck.
function sameBytes(received, expected) {
  if (!received || received.byteLength !== expected.byteLength) return false;
  return crypto.sha256(received, 'hex') === crypto.sha256(expected.buffer, 'hex');
}

export function setup() {
  const res = http.post(`${BASE_URL}/files/k6-seed.txt`, 'hello from k6\n', { timeout: TIMEOUT });
  if (res.status !== 200 && res.status !== 201) {
    throw new Error(`Server not reachable or upload broken at ${BASE_URL}: status ${res.status} ${res.error || ''}`);
  }
}

export function browse() {
  const home = track(http.get(`${BASE_URL}/`, { timeout: TIMEOUT, tags: { name: 'GET /' } }));
  check(home, {
    'home: status 200': (r) => r.status === 200,
    'home: has body': (r) => typeof r.body === 'string' && r.body.includes('home page'),
  });

  const file = track(http.get(`${BASE_URL}/files/k6-seed.txt`, { timeout: TIMEOUT, tags: { name: 'GET /files/{name}' } }));
  check(file, {
    'file: status 200': (r) => r.status === 200,
    'file: content matches': (r) => r.body === 'hello from k6\n',
    'file: text content type': (r) => (r.headers['Content-Type'] || '').startsWith('text/plain'),
  });

  sleep(0.5);
}

// Generating random bytes in JS is slow, so build the payload once per VU and stamp
// the iteration number into the first bytes so every upload is still different.
const payload = randomBytes(UPLOAD_KB * 1024);

export function upload() {
  const name = `k6-upload-vu${__VU}.bin`;
  const data = payload;
  new DataView(data.buffer).setUint32(0, __ITER);

  const up = track(http.post(`${BASE_URL}/files/${name}`, data.buffer, {
    timeout: TIMEOUT,
    headers: { 'Content-Type': 'application/octet-stream' },
    tags: { name: 'POST /files/{name}' },
  }));
  check(up, { 'upload: status 200/201': (r) => r.status === 200 || r.status === 201 });

  const down = track(http.get(`${BASE_URL}/files/${name}`, {
    timeout: TIMEOUT,
    responseType: 'binary',
    tags: { name: 'GET /files/{name} (binary)' },
  }));
  check(down, {
    'download: status 200': (r) => r.status === 200,
    'download: bytes identical': (r) => sameBytes(r.body, data),
  });
}

export function edgeCases() {
  // These requests are expected to fail with 4xx, so don't count them in http_req_failed.
  const expect = (status) => ({ timeout: TIMEOUT, responseCallback: http.expectedStatuses(status) });

  check(http.post(`${BASE_URL}/files/..%2Fk6-escape.txt`, 'x', expect(400)), {
    'edge: path traversal rejected (400)': (r) => r.status === 400,
  });
  check(http.get(`${BASE_URL}/files/k6-does-not-exist.txt`, expect(404)), {
    'edge: missing file (404)': (r) => r.status === 404,
  });
  check(http.get(`${BASE_URL}/no/such/route`, expect(404)), {
    'edge: unknown route (404)': (r) => r.status === 404,
  });
  check(http.put(`${BASE_URL}/`, 'x', expect(405)), {
    'edge: wrong method (405)': (r) => r.status === 405,
  });

  // One byte over the 10 MB limit. The server answers 413 and closes without reading the
  // body, so depending on timing the client may see the 413 or a connection reset.
  const tooBig = http.post(`${BASE_URL}/files/k6-too-big.bin`, new Uint8Array(10 * 1024 * 1024 + 1).buffer,
    { timeout: TIMEOUT, responseCallback: http.expectedStatuses(413, 0) });
  check(tooBig, {
    'edge: over 10 MB rejected (413 or reset)': (r) => r.status === 413 || r.status === 0,
  });
}
