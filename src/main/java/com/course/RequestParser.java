package com.course;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class RequestParser
{
    private final InputStream in;


    public RequestParser(InputStream in) throws IOException
    {
        this.in = in;
    }


    public HttpRequest parse() throws IOException
    {
        String requestLine = readLine();

        if(requestLine == null)
        {
            return null;
        }

        String[] request = requestLine.split(" ");

        if(request.length != 3)
        {
            return null;
        }

        String method = request[0];
        String path = request[1];

        String message;
        Map<String , String> header = new HashMap<>();
        while((message = readLine()) != null && !message.isEmpty())
        {
            int index = message.indexOf(":");
            if(index > 0)
            {
                String name = message.substring(0 , index).trim().toLowerCase();
                String value = message.substring(index + 1).trim();
                header.put(name , value);
            }
        }

        int contentLength = Integer.parseInt(header.getOrDefault("content-length" ,"0"));

        byte[] body = new byte[0];

        if(contentLength > 0)
        {
            body = in.readNBytes(contentLength);
        }


        String text = new String(body, StandardCharsets.UTF_8);

        return new HttpRequest(method,path,header,text);
    }



    public String readLine() throws IOException
    {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();

        int b;
        while((b = in.read()) != -1)
        {
            if(b == '\n') break;
            if(b != '\r') buf.write(b);
        }

        if(b == -1 && buf.size() == 0) return null;

        return buf.toString(StandardCharsets.ISO_8859_1);
    }
}
