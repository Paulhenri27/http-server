package com.course.handler;

import com.course.HttpRequest;
import com.course.HttpResponse;

import java.util.Map;

public interface Handler
{

    HttpResponse response(HttpRequest httpRequest,Map<String , String> matchPath);
}
