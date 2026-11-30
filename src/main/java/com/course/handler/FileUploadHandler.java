package com.course.handler;

import com.course.HttpRequest;
import com.course.HttpResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class FileUploadHandler implements Handler
{
    private final Path baseDir;

    public FileUploadHandler(Path files)
    {
        this.baseDir = files;
    }

    @Override
    public HttpResponse response(HttpRequest request,Map<String , String> matchPath)
    {
        Path filePath = FilePaths.resolveInside(baseDir, matchPath.get("name"));
        if (filePath == null) return HttpResponse.error(400, "BAD REQUEST");

        // RequestParser has already validated the value; here we only require that it was sent.
        if (!request.header().containsKey("content-length"))
        {
            return HttpResponse.error(411 , "LENGTH REQUIRED");
        }

        try
        {
            Files.createDirectories(filePath.getParent());
            boolean existed = Files.exists(filePath);
            Files.write(filePath, request.body());

            return existed
                    ? HttpResponse.html("<div>File replaced</div>")
                    : HttpResponse.created("<div>File uploaded</div>");
        }
        catch (IOException e)
        {
            return HttpResponse.error(500 , "UPLOAD FAILED");
        }
    }
}
