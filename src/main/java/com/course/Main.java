package com.course;

import com.course.handler.FileHandler;
import com.course.handler.Handler;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;

public class Main
{
    public static void main(String[] args) throws IOException
    {
        try(ServerSocket serverSocket = new ServerSocket(8080))
        {
            Router router  = new Router();

            Handler fileHandler = new FileHandler(Path.of("files"));

            router.add("GET" , "/file/{name}" , fileHandler);

            while(true)
            {
                Socket socket = serverSocket.accept();
                EchoServer echoServer = new EchoServer(socket,router);
                echoServer.start();
            }
        }

    }
}