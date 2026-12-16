package com.rbma.hostel.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** An HTTP request in a simple form that controllers can use. */
public class Request {

    public static final String SESSION_COOKIE = "HMS_SESSION";

    private final String method;
    private final String path;
    private final Map<String, String> query;
    private final Map<String, String> form;
    private final Map<String, String> pathParams = new HashMap<>();
    private final String remoteAddress;
    private final SessionManager sessions;
    private Session session;
    private boolean newSession;

    public Request(String method, String path, String rawQuery, String formBody,
                   String sessionId, String remoteAddress, SessionManager sessions) {
        this.method = method.toUpperCase();
        this.path = path;
        this.query = parse(rawQuery);
        this.form = parse(formBody);
        this.remoteAddress = remoteAddress;
        this.sessions = sessions;
        this.session = sessions == null ? null : sessions.find(sessionId);
    }

    public String method() {
        return method;
    }

    public String path() {
        return path;
    }

    public String remoteAddress() {
        return remoteAddress;
    }

    /** A value from the submitted form, or else from the query string; never null. */
    public String param(String name) {
        String value = form.get(name);
        if (value == null) {
            value = query.get(name);
        }
        return value == null ? "" : value.trim();
    }

    /** A value from the URL pattern, for example {id} in /bookings/{id}. */
    public String pathParam(String name) {
        return pathParams.getOrDefault(name, "");
    }

    void setPathParams(Map<String, String> values) {
        pathParams.clear();
        pathParams.putAll(values);
    }

    /** The current session; creates one if needed. */
    public Session session() {
        if (session == null) {
            session = sessions.create();
            newSession = true;
        }
        return session;
    }

    /** Throws away the old session and starts a new one (used at login and logout). */
    public Session renewSession() {
        sessions.invalidate(session);
        session = sessions.create();
        newSession = true;
        return session;
    }

    public boolean isNewSession() {
        return newSession;
    }

    public String sessionId() {
        return session == null ? null : session.getId();
    }

    /** The logged-in staff member, or null. */
    public SessionUser user() {
        return session == null ? null : session.getUser();
    }

    /** Shortcut for a flash message on the next page. */
    public void flash(String type, String message) {
        session().flash(type, message);
    }

    static Map<String, String> parse(String text) {
        Map<String, String> values = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return values;
        }
        for (String pair : text.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            values.putIfAbsent(URLDecoder.decode(key, StandardCharsets.UTF_8),
                    URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return values;
    }
}
