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
    private final Router router;

    public EchoServer(Socket socket,Router router)
    {
        this.socket = socket;
        this.router = router;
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
              HttpResponse response = HttpResponse.error(400,"BAD REQUEST");
              response.send(out);
              return;
            }

            HttpResponse response = router.routing(httpRequest);

            response.send(out);
        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }
    }
}
