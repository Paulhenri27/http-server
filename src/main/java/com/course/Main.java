package com.course;

import com.course.handler.*;
import com.course.router.Router;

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
        Router router = createRouter();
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

    private static Router createRouter()
    {
        Router router  = new Router();

        Handler fileHandler = new FileHandler(Path.of("files"));
        Handler fileUploadHandler = new FileUploadHandler(Path.of("files"));
        Handler homeHandler = new HomeHandler();
        Handler echoHandler = new EchoHandler();
        Handler userAgentHandler = new UserAgentHandler();

        router.add("GET" , "/files/{name}" , fileHandler);
        router.add("POST" , "/files/{name}" , fileUploadHandler);
        router.add("GET" , "/" , homeHandler);
        router.add("GET" , "/echo/{text}" , echoHandler);
        router.add("GET" , "/user-agent" , userAgentHandler);
        return router;
    }
}