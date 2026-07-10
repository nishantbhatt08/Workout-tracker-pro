package com.workout;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private static SessionManager instance;
    private final Map<String, String> sessions = new ConcurrentHashMap<>();
    private final Map<String, Long> sessionExpiry = new ConcurrentHashMap<>();
    private final long SESSION_TIMEOUT = 24 * 60 * 60 * 1000;
    
    private SessionManager() {}
    
    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }
    
    public String createSession(String username) {
        String sessionId = UUID.randomUUID().toString();
        sessions.put(sessionId, username);
        sessionExpiry.put(sessionId, System.currentTimeMillis() + SESSION_TIMEOUT);
        return sessionId;
    }
    
    public String getUsername(String sessionId) {
        if (!sessions.containsKey(sessionId)) return null;
        if (sessionExpiry.get(sessionId) < System.currentTimeMillis()) {
            sessions.remove(sessionId);
            sessionExpiry.remove(sessionId);
            return null;
        }
        sessionExpiry.put(sessionId, System.currentTimeMillis() + SESSION_TIMEOUT);
        return sessions.get(sessionId);
    }
    
    public void logout(String sessionId) {
        sessions.remove(sessionId);
        sessionExpiry.remove(sessionId);
    }
    
    public boolean isValidSession(String sessionId) {
        return getUsername(sessionId) != null;
    }
}
