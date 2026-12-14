package com.course;

import com.course.exception.BadRequestException;
import com.course.exception.FileTooLargeException;
import com.course.exception.LengthRequiredException;
import com.course.http.HttpRequest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class RequestParser
{
    private final InputStream in;

    private final long maxBytes = 10L * 1024 * 1024;


    public RequestParser(InputStream in) throws IOException
    {
        this.in = in;
    }

    public HttpRequest parse() throws IOException, BadRequestException, FileTooLargeException, LengthRequiredException
    {
        String requestLine = readLine();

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

        boolean hasTrailingSlash = path != null && path.length() > 1 && path.endsWith("/");

        if(hasTrailingSlash)
        {
            throw new BadRequestException("Path should not contain trailing slash");
        }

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

        if(header.containsKey("transfer-encoding"))
        {
            throw new LengthRequiredException("Transfer-Encoding is not supported");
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

        if(contentLength > maxBytes)
        {
            throw new FileTooLargeException("File is too large");
        }

        byte[] body = new byte[0];

        if(contentLength > 0)
        {
            body = in.readNBytes(contentLength);
        }

        if(body.length < contentLength)
        {
            throw new BadRequestException("Length Mismatch");
        }

        return new HttpRequest(method,path,version,header,body);
    }

    private String readLine() throws IOException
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
