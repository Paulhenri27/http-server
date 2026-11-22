package com.course;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class EchoServer extends Thread
{

    private final Socket socket;

    public EchoServer(Socket socket)
    {
        this.socket = socket;
    }


    @Override
    public void run()
    {
        try(socket;
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream())
        {
            String requestLine = readLine(in);

            if(requestLine == null)
            {
                return;
            }

            String[] request = requestLine.split(" ");

            String method = request[0];
            String path = request[1];


            if(request.length != 3)
            {
                sendHttpResponse(out, "<div>Bad Request</div>" , "HTTP/1.1 400 BAD REQUEST");
                return;
            }

            if(path.equals("/"))
            {
                String body = "<div>Hello world?!</div>";
                String code = "HTTP/1.1 200 OK";
                sendHttpResponse(out,body,code);
            }
            else
            {
                String body = "<div>NOT FOUND</div>";
                String code = "HTTP/1.1 404 NOT FOUND";
                sendHttpResponse(out,body,code);
                return;
            }

            String message;
            Map<String , String> header = new HashMap<>();
            while((message = readLine(in)) != null && !message.isEmpty())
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

            System.out.println("content length: " + contentLength);

            byte[] body = null;
            if(contentLength > 0)
            {
                body = in.readNBytes(contentLength);
            }


            System.out.println(body.length);

            if(body.length < contentLength)
            {
                String text = "<div>BAD REQUEST</div>";
                String code = "HTTP/1.1 400 BAD REQUEST";
                sendHttpResponse(out,text,code);
                return;
            }

            String text = new String(body, StandardCharsets.UTF_8);

            System.out.println(text);


        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }
    }


    public void sendHttpResponse(OutputStream out , String body,String code) throws IOException
    {
        String response = code + "\r\n"+
                "Content-type: text/html\r\n"+
                "Content-length: " + body.length() + "\r\n"+
                "\r\n" +
                body;

        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);

        out.write(responseBytes);
        out.flush();
    }

    public String readLine(InputStream in) throws IOException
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
