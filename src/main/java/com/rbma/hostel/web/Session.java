package com.rbma.hostel.web;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** One browser session (kept in memory on the server). */
public class Session {

    private final String id;
    private final Map<String, Object> attributes = new ConcurrentHashMap<>();
    private volatile long lastAccess = System.currentTimeMillis();

    public Session(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public Object get(String name) {
        return attributes.get(name);
    }

    public void set(String name, Object value) {
        if (value == null) {
            attributes.remove(name);
        } else {
            attributes.put(name, value);
        }
    }

    public SessionUser getUser() {
        return (SessionUser) attributes.get("user");
    }

    public void setUser(SessionUser user) {
        set("user", user);
    }

    /** Stores a one-time message shown on the next page (type = success or error). */
    public void flash(String type, String message) {
        set("flash", new String[] {type, message});
    }

    /** Returns and removes the one-time message, or null. */
    public String[] takeFlash() {
        return (String[]) attributes.remove("flash");
    }

    void touch() {
        lastAccess = System.currentTimeMillis();
    }

    long getLastAccess() {
        return lastAccess;
    }
}
