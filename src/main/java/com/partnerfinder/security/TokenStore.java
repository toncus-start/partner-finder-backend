package com.partnerfinder.security;

import com.partnerfinder.repository.TokenRepository;
import com.partnerfinder.repository.TokenRepository.TokenRow;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Bearer-token store for the API.
 *
 * POST /api/auth/login issues a random UUID token valid for a configurable
 * duration (app.auth.token-validity, default 7 days).
 *
 * Tokens are persisted to the database (table {@code auth_token}) rather than
 * kept in memory. The previous in-memory implementation lost every session when
 * the server restarted — which on the Render free tier happens whenever the
 * instance sleeps and wakes — so users were forced to log in again on every
 * app open. Database-backed tokens survive restarts, so the app stays logged
 * in across sleep/wake cycles (until the token genuinely expires).
 */
@Component
public class TokenStore {

    private final TokenRepository tokenRepository;

    public TokenStore(TokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    public String issue(String username, Duration validity) {
        String token = UUID.randomUUID().toString();
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(validity);
        tokenRepository.save(token, username, issuedAt, expiresAt);

        // Opportunistic cleanup so expired tokens do not pile up in the table.
        tokenRepository.deleteExpired(issuedAt);
        return token;
    }

    public boolean isValid(String token) {
        if (token == null) {
            return false;
        }
        Optional<TokenRow> row = tokenRepository.find(token);
        if (row.isEmpty()) {
            return false;
        }
        if (Instant.now().isAfter(row.get().expiresAt())) {
            // Token genuinely expired — remove it so it cannot be reused.
            tokenRepository.delete(token);
            return false;
        }
        return true;
    }

    public String usernameOf(String token) {
        if (token == null) {
            return null;
        }
        return tokenRepository.find(token).map(TokenRow::username).orElse(null);
    }

    public void revoke(String token) {
        if (token != null) {
            tokenRepository.delete(token);
        }
    }
}
