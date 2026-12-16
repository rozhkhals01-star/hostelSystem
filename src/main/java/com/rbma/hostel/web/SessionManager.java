package com.rbma.hostel.web;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Creates and finds sessions. Session IDs are long random values that cannot be guessed. */
public class SessionManager {

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final long timeoutMillis;

    public SessionManager(int timeoutMinutes) {
        this.timeoutMillis = timeoutMinutes * 60_000L;
    }

    public Session find(String id) {
        if (id == null) {
            return null;
        }
        Session session = sessions.get(id);
        if (session == null) {
            return null;
        }
        if (System.currentTimeMillis() - session.getLastAccess() > timeoutMillis) {
            sessions.remove(id);
            return null;
        }
        session.touch();
        return session;
    }

    public Session create() {
        removeExpired();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Session session = new Session(id);
        sessions.put(id, session);
        return session;
    }

    public void invalidate(Session session) {
        if (session != null) {
            sessions.remove(session.getId());
        }
    }

    private void removeExpired() {
        long now = System.currentTimeMillis();
        sessions.values().removeIf(s -> now - s.getLastAccess() > timeoutMillis);
    }
}
