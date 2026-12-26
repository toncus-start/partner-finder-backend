package com.partnerfinder.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory bearer-token store.
 *
 * POST /api/auth/login issues a random UUID token that is valid for a
 * configurable duration (app.auth.token-validity, default 12 hours).
 * Tokens are kept in memory only: if the server restarts (e.g. a Render
 * free-tier re-deploy) clients simply log in again.
 */
@Component
public class TokenStore {

    private record TokenEntry(String username, Instant expiresAt) {}

    private final Map<String, TokenEntry> tokens = new ConcurrentHashMap<>();

    public String issue(String username, Duration validity) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, new TokenEntry(username, Instant.now().plus(validity)));
        return token;
    }

    public boolean isValid(String token) {
        if (token == null) {
            return false;
        }
        TokenEntry entry = tokens.get(token);
        if (entry == null) {
            return false;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            tokens.remove(token);
            return false;
        }
        return true;
    }

    public String usernameOf(String token) {
        TokenEntry entry = tokens.get(token);
        return entry == null ? null : entry.username();
    }

    public void revoke(String token) {
        if (token != null) {
            tokens.remove(token);
        }
    }
}
