# k6 load test

[`load-test.js`](load-test.js) drives the server with [k6](https://k6.io).

## Run it

Start the server (from the project root, so uploads land in `files/`), then in another terminal:

```powershell
k6 run k6/load-test.js
```

If `k6` isn't on your PATH, use `& "C:\Program Files\k6\k6.exe" run k6/load-test.js`.

Options (passed with `-e NAME=value`):

| Variable    | Default                 | Meaning                                    |
|-------------|-------------------------|--------------------------------------------|
| `BASE_URL`  | `http://localhost:8080` | Server to test                             |
| `PROFILE`   | `load`                  | `load` (≤ 10 clients) or `stress` (~40)    |
| `UPLOAD_KB` | `64`                    | Size of each uploaded file                 |

## What it does

| Scenario     | Load                                         | Checks                                                                 |
|--------------|----------------------------------------------|------------------------------------------------------------------------|
| `edge_cases` | 1 pass at startup                            | path traversal → 400, missing file → 404, unknown route → 404, wrong method → 405, > 10 MB → 413 |
| `browse`     | ramps to 5 clients (30 in `stress`), 0.5 s think time | `GET /` and `GET /file/k6-seed.txt` return 200 with the right body and type |
| `upload`     | 10 uploads/s (20 in `stress`)                | binary `POST` returns 200/201 and `GET` returns identical bytes        |

Thresholds (the run fails if any is crossed): ≥ 99 % checks pass, < 1 % failed requests,
p95 < 100 ms for browse and < 300 ms for upload, and ≥ 90 % of requests reuse a
keep-alive connection.

The test writes `k6-seed.txt`, `k6-upload-vu<N>.bin` (one per upload client) and, if the
413 check ever fails, `k6-too-big.bin` into the server's `files/` folder.

## What to expect

- **`load` should pass.** A few `dropped_iterations` can show up when the machine stalls
  briefly; k6 and the server share the CPU, so timings vary between runs.
- **`stress` is expected to fail.** The server has 10 worker threads, and each keep-alive
  connection holds one until it has been idle for 5 s. With more than 10 clients, the extra
  ones aren't served and their requests time out after 10 s.
- The 413 check may log `Request Failed … forcibly closed`: the server replies 413 and closes
  without reading the 10 MB body, so the client can get a reset while still sending. That
  case counts as a pass.
