package com.course;

import java.util.Locale;
import java.util.Map;

public record HttpRequest(String method , String path, String version, Map<String,String> header , byte[] body)
{

    public boolean keepAlive()
    {
        String connection = header.getOrDefault("connection", "").toLowerCase(Locale.ROOT);

        System.out.println("Connection: " + connection);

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
            System.out.println("Part:" + part);
            if (part.trim().equals(token)) return true;
        }
        return false;
    }
}
