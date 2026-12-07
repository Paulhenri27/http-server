package com.course.handler;

import com.course.HttpRequest;
import com.course.HttpResponse;

import java.util.Map;

public class UserAgentHandler implements Handler
{
    @Override
    public HttpResponse response(HttpRequest request, Map<String , String> matchPath)
    {
        if(!request.header().containsKey("user-agent"))
        {
            return HttpResponse.error(400,"BAD REQUEST");
        }

        String userAgent = request.header().get("user-agent");

        String jsonText = """
                {
                 "user-agent": "%s"
                }
                """.formatted(userAgent);

        return HttpResponse.json(jsonText);
    }
}
