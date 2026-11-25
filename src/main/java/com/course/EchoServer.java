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

            RequestParser request = new RequestParser(in);

            HttpRequest httpRequest = request.parse();


            if(httpRequest == null)
            {
                sendHttpResponse(out, "<div>Bad Request</div>" , "HTTP/1.1 400 BAD REQUEST");
                return;
            }


            if(httpRequest.path().equals("/"))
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
            }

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

}
