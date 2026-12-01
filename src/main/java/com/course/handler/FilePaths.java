package com.course.handler;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;

final class FilePaths
{
    private FilePaths() {}

    static Path resolveInside(Path baseDir, String name)
    {
        Path base = baseDir.toAbsolutePath().normalize();
        try
        {
            Path filePath = base.resolve(name).normalize();
            return base.equals(filePath.getParent()) ? filePath : null;
        }
        catch (InvalidPathException e)
        {
            return null;
        }
    }
}
