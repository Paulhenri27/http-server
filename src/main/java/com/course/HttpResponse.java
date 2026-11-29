package com.course;

import java.io.*;
import java.nio.charset.StandardCharsets;

public class HttpResponse
{
    private int status;
    private String reason;
    private String contentType;
    private String body;

    public HttpResponse(int status,String reason,String contentType,String body)
    {
        this.status = status;
        this.reason = reason;
        this.contentType = contentType;
        this.body = body;
    }

    public static HttpResponse json(String json)
    {
        return new HttpResponse(200, "OK", "application/json; charset=utf-8", json);
    }

    public static HttpResponse html(String body)
    {
        return new HttpResponse(200, "OK", "text/html; charset=utf-8", body);
    }


    public static HttpResponse error(int status, String reason) {
        return new HttpResponse(status, reason, "text/plain; charset=utf-8", status + " " + reason);
    }


    public void send(OutputStream out, boolean keepAlive) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String head = "HTTP/1.1 " + status + " " + reason + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + bytes.length + "\r\n"
                + "Connection: " + (keepAlive ? "keep-alive" : "close") + "\r\n"
                + "\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        out.write(bytes);
        out.flush();
    }
}
