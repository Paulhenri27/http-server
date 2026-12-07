package com.course.handler;

import com.course.http.HttpRequest;
import com.course.http.HttpResponse;

import java.util.Map;

public interface Handler
{

    HttpResponse response(HttpRequest httpRequest,Map<String , String> matchPath);
}
