package com.course;

import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class EchoServer
{
    /**
     * How long an open connection may sit idle between requests before we close it.
     * Kept short because every open connection holds one of the pool's threads.
     */
    private static final int IDLE_TIMEOUT_MS = 5_000;

    public static void handle(Socket socket ,  Router router)
    {
        try(socket;
            InputStream in = new BufferedInputStream(socket.getInputStream());
            OutputStream out = new BufferedOutputStream(socket.getOutputStream()))
        {
            socket.setSoTimeout(IDLE_TIMEOUT_MS);
            // One parser per connection, so bytes of a following request are never lost.
            RequestParser parser = new RequestParser(in);

            boolean keepAlive = true;
            while(keepAlive)
            {
                HttpRequest httpRequest;
                try
                {
                    httpRequest = parser.parse();
                }
                catch (BadRequestException e)
                {
                    // We can't trust where the next request starts, so close after replying.
                    HttpResponse.error(400,"BAD REQUEST").send(out, false);
                    return;
                }

                if(httpRequest == null)
                {
                    return; // client closed the connection
                }

                keepAlive = httpRequest.keepAlive();
                HttpResponse response = router.routing(httpRequest);
                response.send(out, keepAlive);
            }
        }
        catch (SocketTimeoutException e)
        {
            // Idle connection timed out: normal end of a keep-alive connection.
        }
        catch (IOException e)
        {
            // Client reset or broken pipe; nothing more we can send on this socket.
            System.err.println("Connection error: " + e.getMessage());
        }
    }
}
