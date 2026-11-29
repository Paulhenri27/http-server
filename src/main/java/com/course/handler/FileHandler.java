package com.course.handler;

import com.course.HttpRequest;
import com.course.HttpResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;

public class FileHandler implements Handler
{

    private final Path baseDir;

    public FileHandler(Path baseDir)
    {
        this.baseDir = baseDir;
    }

    @Override
    public HttpResponse response(HttpRequest httpRequest, Map<String , String> matchPath)
    {

        String fileName = matchPath.get("name");
        Path file = baseDir.resolve(fileName);

        try
        {
           String body  = Files.readString(file);
           return HttpResponse.html(body);
        }
        catch (NoSuchFileException e)
        {
            return HttpResponse.error(404,"NOT FOUND");
        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }
    }
}
