package com.course.router;

import com.course.handler.Handler;
import com.course.http.HttpRequest;
import com.course.http.HttpResponse;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Router
{
    public record Segment(SegmentType type, String name) {}

    public record Route(String method, List<Segment> segmentList, Handler handler) {}

    private final List<Route> routes = new ArrayList<>();



    public void add(String method, String path, Handler handler)
    {
        List<Segment> segments = createSegments(path);
        routes.add(new Route(method.toUpperCase(Locale.ROOT), segments, handler));


        routes.sort((a, b) -> Integer.compare(countStatic(b), countStatic(a)));
    }

    private List<Segment> createSegments(String path)
    {
        List<Segment> segmentList = new ArrayList<>();
        Set<String> variableNames = new HashSet<>();

        for (String piece : splitPath(path))
        {
            if (piece.length() >= 2 && piece.startsWith("{") && piece.endsWith("}"))
            {
                String name = piece.substring(1, piece.length() - 1);

                if (name.isEmpty())
                {
                    throw new IllegalArgumentException("Empty variable name in route: " + path);
                }
                if (!variableNames.add(name))
                {
                    throw new IllegalArgumentException("Duplicate variable '" + name + "' in route: " + path);
                }
                segmentList.add(new Segment(SegmentType.VARIABLE, name));
            }
            else
            {
                segmentList.add(new Segment(SegmentType.STATIC, piece));
            }
        }

        return List.copyOf(segmentList);
    }



    public HttpResponse routing(HttpRequest httpRequest)
    {
        List<String> requestSegments;
        try
        {
            requestSegments = parseRequestPath(httpRequest.path());
        }
        catch (IllegalArgumentException e)
        {
            return HttpResponse.error(400, "BAD REQUEST");
        }

        String method = httpRequest.method().toUpperCase(Locale.ROOT);
        Set<String> allowedMethods = new LinkedHashSet<>();

        for (Route route : routes)
        {
            Map<String, String> pathParams = matchPath(route, requestSegments);

            if (pathParams == null)
            {
                continue;
            }
            if (route.method().equals(method))
            {
                return route.handler().response(httpRequest, pathParams);
            }
            allowedMethods.add(route.method());
        }


        if (allowedMethods.isEmpty())
        {
            return HttpResponse.error(404, "NOT FOUND");
        }


        return HttpResponse.error(405, "METHOD NOT ALLOWED");
    }

    private Map<String, String> matchPath(Route route, List<String> requestSegments)
    {
        List<Segment> pattern = route.segmentList();

        if (pattern.size() != requestSegments.size())
        {
            return null;
        }

        Map<String, String> pathParams = new HashMap<>();

        for (int i = 0; i < pattern.size(); i++)
        {
            Segment routeSegment = pattern.get(i);
            String requestSegment = requestSegments.get(i);

            if (routeSegment.type() == SegmentType.STATIC)
            {
                if (!routeSegment.name().equals(requestSegment))
                {
                    return null;
                }
            }
            else
            {
                pathParams.put(routeSegment.name(), requestSegment);
            }
        }
        return pathParams;
    }

    private List<String> parseRequestPath(String rawPath)
    {
        int queryStart = rawPath.indexOf('?');
        String path = (queryStart == -1) ? rawPath : rawPath.substring(0, queryStart);

        List<String> decoded = new ArrayList<>();
        for (String piece : splitPath(path))
        {

            decoded.add(URLDecoder.decode(piece.replace("+", "%2B"), StandardCharsets.UTF_8));
        }
        return decoded;
    }


    private static List<String> splitPath(String path)
    {
        List<String> pieces = new ArrayList<>();
        for (String piece : path.split("/"))
        {
            if (!piece.isEmpty())
            {
                pieces.add(piece);
            }
        }
        return pieces;
    }

    private static int countStatic(Route route)
    {
        int count = 0;
        for (Segment segment : route.segmentList())
        {
            if (segment.type() == SegmentType.STATIC)
            {
                count++;
            }
        }
        return count;
    }
}