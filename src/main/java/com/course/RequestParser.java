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


    /**
     * Reads the next request from the stream.
     *
     * @return the request, or {@code null} if the client closed the connection
     *         cleanly before sending another request
     * @throws BadRequestException if the request is malformed
     */
    public HttpRequest parse() throws IOException, BadRequestException
    {
        String requestLine = readLine();

        // RFC 9112: a server should ignore empty lines received before the request line.
        while(requestLine != null && requestLine.isEmpty())
        {
            requestLine = readLine();
        }

        if(requestLine == null)
        {
            return null;
        }

        String[] request = requestLine.split(" ");

        if(request.length != 3)
        {
            throw new BadRequestException("Malformed request line: " + requestLine);
        }

        String method = request[0];
        String path = request[1];
        String version = request[2];

        String message;
        Map<String , String> header = new HashMap<>();
        while((message = readLine()) != null && !message.isEmpty())
        {
            int index = message.indexOf(":");
            if(index > 0)
            {
                String name = message.substring(0 , index).trim().toLowerCase();
                String value = message.substring(index + 1).trim();

                System.out.println(name + ": " + value);
                header.put(name , value);
            }
        }

        int contentLength;
        try
        {
            contentLength = Integer.parseInt(header.getOrDefault("content-length" ,"0"));
        }
        catch (NumberFormatException e)
        {
            throw new BadRequestException("Invalid Content-Length");
        }

        if(contentLength < 0)
        {
            throw new BadRequestException("Invalid Content-Length");
        }

        byte[] body = new byte[0];

        if(contentLength > 0)
        {
            body = in.readNBytes(contentLength);
        }


        String text = new String(body, StandardCharsets.UTF_8);

        return new HttpRequest(method,path,version,header,text);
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
