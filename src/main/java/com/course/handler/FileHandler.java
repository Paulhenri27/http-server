package com.course.handler;

import com.course.http.HttpRequest;
import com.course.http.HttpResponse;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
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
        Path filePath = FilePaths.resolveInside(baseDir, matchPath.get("name"));
        if (filePath == null) return HttpResponse.error(400, "BAD REQUEST");

        try
        {
            byte[] data = Files.readAllBytes(filePath);
            return HttpResponse.bytes(data, contentType(filePath, data));
        }
        catch (NoSuchFileException e)
        {
            return HttpResponse.error(404,"NOT FOUND");
        }
        catch (IOException e)
        {
            return HttpResponse.error(500, "INTERNAL SERVER ERROR");
        }
    }

    /**
     * Guesses the type from the file extension. For files without a known extension,
     * valid UTF-8 is served as plain text and anything else as a binary download.
     */
    private static String contentType(Path file, byte[] data)
    {
        try
        {
            String probed = Files.probeContentType(file);
            if (probed != null)
            {
                return probed.startsWith("text/") ? probed + "; charset=utf-8" : probed;
            }
        }
        catch (IOException ignored)
        {
            // fall through to content sniffing
        }

        try
        {
            StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data));
            return "text/plain; charset=utf-8";
        }
        catch (CharacterCodingException e)
        {
            return "application/octet-stream";
        }
    }
}
