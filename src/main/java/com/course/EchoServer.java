package com.course;

import com.course.exception.BadRequestException;
import com.course.exception.FileTooLargeException;
import com.course.exception.LengthRequiredException;

import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class EchoServer
{

    private static final int IDLE_TIMEOUT_MS = 5_000;

    public static void handle(Socket socket ,  Router router)
    {
        try(socket;
            InputStream in = new BufferedInputStream(socket.getInputStream());
            OutputStream out = new BufferedOutputStream(socket.getOutputStream()))
        {
            socket.setSoTimeout(IDLE_TIMEOUT_MS);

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
                    HttpResponse.error(400,"BAD REQUEST").send(out, false);
                    return;
                }
                catch (FileTooLargeException e)
                {
                    HttpResponse.error(413,"PAYLOAD TOO LARGE").send(out, false);
                    return;
                }
                catch (LengthRequiredException e)
                {
                    HttpResponse.error(411,"LENGTH REQUIRED").send(out, false);
                    return;
                }

                if(httpRequest == null)
                {
                    return;
                }

                keepAlive = httpRequest.keepAlive();
                HttpResponse response;
                try
                {
                    response = router.routing(httpRequest);
                }
                catch (RuntimeException e)
                {
                    // A handler bug must still produce a response (and a log entry);
                    // otherwise the client just sees the connection drop.
                    System.err.println("Handler failed for " + httpRequest.method() + " " + httpRequest.path());
                    e.printStackTrace();
                    response = HttpResponse.error(500, "INTERNAL SERVER ERROR");
                }
                response.send(out, keepAlive);
            }
        }
        catch (SocketTimeoutException e)
        {
            // Idle connection timed out: normal end of a keep-alive connection.
        }
        catch (IOException e)
        {
            System.err.println("Connection error: " + e.getMessage());
        }
    }
}
