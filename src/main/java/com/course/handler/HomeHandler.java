package com.course.handler;

import com.course.HttpRequest;
import com.course.HttpResponse;


import java.util.Map;

public class HomeHandler implements Handler
{
    @Override
    public HttpResponse response(HttpRequest request , Map<String , String> matchPath)
    {
        String body  = "<div>Hello this is the home page</div>";
        return HttpResponse.html(body);
    }
}
