package com.course.handler;

import com.course.HttpRequest;
import com.course.HttpResponse;

public interface Handler
{
    public HttpResponse response(HttpRequest httpRequest);
}
