package com.course;

import java.util.Locale;
import java.util.Map;

public record HttpRequest(String method , String path, String version, Map<String,String> header , String body)
{
    /**
     * Whether the client wants the connection kept open after this request.
     * HTTP/1.1 is persistent by default unless the client sends "Connection: close";
     * HTTP/1.0 is closed by default unless the client sends "Connection: keep-alive".
     */
    public boolean keepAlive()
    {
        String connection = header.getOrDefault("connection", "").toLowerCase(Locale.ROOT);

        if ("HTTP/1.1".equals(version))
        {
            return !hasToken(connection, "close");
        }
        if ("HTTP/1.0".equals(version))
        {
            return hasToken(connection, "keep-alive");
        }
        return false;
    }

    private static boolean hasToken(String headerValue, String token)
    {
        for (String part : headerValue.split(","))
        {
            if (part.trim().equals(token)) return true;
        }
        return false;
    }
}
