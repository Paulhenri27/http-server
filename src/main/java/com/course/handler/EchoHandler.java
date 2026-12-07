package com.course.handler;

import com.course.http.HttpRequest;
import com.course.http.HttpResponse;

import java.util.Map;

public class EchoHandler implements Handler
{
    @Override
    public HttpResponse response(HttpRequest request, Map<String , String> matchPath)
    {
        if (!matchPath.containsKey("text"))
        {
            return HttpResponse.error(400 , "BAD REQUEST");
        }
        String text = matchPath.get("text");

        String jsonText = """
            {
              "text": "%s"
            }
            """.formatted(text);

        return HttpResponse.json(jsonText);
    }
}
