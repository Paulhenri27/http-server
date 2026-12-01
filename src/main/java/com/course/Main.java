package com.course;

import com.course.handler.FileHandler;
import com.course.handler.FileUploadHandler;
import com.course.handler.HomeHandler;
import com.course.handler.Handler;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main
{
    public static void main(String[] args) throws IOException
    {
        ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
        Router router  = new Router();

        Handler fileHandler = new FileHandler(Path.of("files"));
        Handler fileUploadHandler = new FileUploadHandler(Path.of("files"));
        Handler homeHandler = new HomeHandler();

        router.add("GET" , "/file/{name}" , fileHandler);
        router.add("POST" , "/file/{name}" , fileUploadHandler);
        router.add("GET" , "/" , homeHandler);
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        try(ServerSocket serverSocket = new ServerSocket(port))
        {
            while(true)
            {
                Socket socket = serverSocket.accept();
                pool.submit(() -> EchoServer.handle(socket,router));
            }
        }

    }
}