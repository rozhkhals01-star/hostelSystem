package com.rbma.hostel.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends each request to the controller method registered for its URL.
 * Also does the cross-cutting security check (architecture section 8.4):
 * login is required for every STAFF route and the MANAGER role for MANAGER routes.
 */
public class Router {

    private static final Logger LOG = Logger.getLogger(Router.class.getName());

    private record Route(String method, String pattern, Pattern regex, List<String> names,
                         Access access, Handler handler) {
        boolean isLiteral() {
            return names.isEmpty();
        }
    }

    private final List<Route> routes = new ArrayList<>();
    private ErrorPageRenderer errorPages = (req, status, message) ->
            "<!DOCTYPE html><html><body><h1>" + status + "</h1><p>" + Html.esc(message) + "</p></body></html>";

    public void get(String pattern, Access access, Handler handler) {
        add("GET", pattern, access, handler);
    }

    public void post(String pattern, Access access, Handler handler) {
        add("POST", pattern, access, handler);
    }

    /** Serves a file from src/main/resources, for example the style sheet. */
    public void staticResource(String path, String resource, String contentType) {
        get(path, Access.PUBLIC, req -> {
            try (InputStream in = Router.class.getResourceAsStream(resource)) {
                if (in == null) {
                    throw new IOException("Missing resource " + resource);
                }
                return Response.bytes(contentType, in.readAllBytes());
            }
        });
    }

    public void setErrorPageRenderer(ErrorPageRenderer renderer) {
        this.errorPages = renderer;
    }

    private void add(String method, String pattern, Access access, Handler handler) {
        List<String> names = new ArrayList<>();
        Matcher m = Pattern.compile("\\{(\\w+)}").matcher(pattern);
        StringBuilder regex = new StringBuilder();
        int last = 0;
        while (m.find()) {
            regex.append(Pattern.quote(pattern.substring(last, m.start()))).append("([^/]+)");
            names.add(m.group(1));
            last = m.end();
        }
        regex.append(Pattern.quote(pattern.substring(last)));
        routes.add(new Route(method, pattern, Pattern.compile(regex.toString()), names, access, handler));
    }

    public Response handle(Request request) {
        Route route = find(request);
        if (route == null) {
            return error(request, 404, "Page not found.");
        }
        if (route.access() != Access.PUBLIC) {
            SessionUser user = request.user();
            if (user == null) {
                return Response.redirect("/login");
            }
            if (route.access() == Access.MANAGER && !user.isManager()) {
                return error(request, 403, "Access denied. This page is only for hostel managers.");
            }
        }
        try {
            return route.handler().handle(request);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error while handling " + request.method() + " " + request.path(), e);
            return error(request, 500, "Something went wrong. Please try again or contact IT.");
        }
    }

    public Response error(Request request, int status, String message) {
        return Response.html(status, errorPages.render(request, status, message));
    }

    /** Literal routes (like /bookings/new) win over pattern routes (like /bookings/{id}). */
    private Route find(Request request) {
        Route best = null;
        Map<String, String> bestParams = null;
        for (Route route : routes) {
            if (!route.method().equals(request.method())) {
                continue;
            }
            Matcher m = route.regex().matcher(request.path());
            if (!m.matches()) {
                continue;
            }
            if (route.isLiteral()) {
                request.setPathParams(Map.of());
                return route;
            }
            if (best == null) {
                best = route;
                bestParams = new HashMap<>();
                for (int i = 0; i < route.names().size(); i++) {
                    bestParams.put(route.names().get(i), m.group(i + 1));
                }
            }
        }
        if (best != null) {
            request.setPathParams(bestParams);
        }
        return best;
    }
}
