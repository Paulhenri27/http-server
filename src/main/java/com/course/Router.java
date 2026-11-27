package com.course;

import com.course.handler.Handler;

import java.util.HashMap;
import java.util.Map;

public class Router
{

    Map<String, Handler> routerMap = new HashMap<>();

    public Router()
    {
    }


    public void add(String method , String path , Handler handler)
    {
        String key = method + " " + path;
        routerMap.put(key,handler);
    }

    public HttpResponse routing(HttpRequest httpRequest)
    {
        String key = httpRequest.method() + " " + httpRequest.path();

        if(routerMap.containsKey(key))
        {
            return routerMap.get(key).response(httpRequest);
        }
        else
        {
            return HttpResponse.error(404,"NOT FOUND");
        }
    }
}
