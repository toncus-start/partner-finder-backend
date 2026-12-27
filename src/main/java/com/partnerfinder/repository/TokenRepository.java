package com.partnerfinder.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Persistent store for API bearer tokens (table {@code auth_token}).
 *
 * Backed by the database so that tokens survive a server restart — unlike the
 * old in-memory TokenStore, which lost every session when the Render
 * free-tier instance slept and woke.
 */
@Repository
public class TokenRepository {

    /** A stored token row. */
    public record TokenRow(String username, Instant expiresAt) {
    }

    private final JdbcTemplate jdbcTemplate;

    public TokenRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Insert a new token, or replace an existing one (same token). */
    public void save(String token, String username, Instant issuedAt, Instant expiresAt) {
        jdbcTemplate.update(
                "INSERT INTO auth_token (token, username, issued_at, expires_at) VALUES (?, ?, ?, ?) "
                        + "ON CONFLICT (token) DO UPDATE SET "
                        + "  username   = EXCLUDED.username, "
                        + "  issued_at  = EXCLUDED.issued_at, "
                        + "  expires_at = EXCLUDED.expires_at",
                token, username,
                Timestamp.from(issuedAt), Timestamp.from(expiresAt));
    }

    /** Look up a token's user and expiry, or empty if it does not exist. */
    public Optional<TokenRow> find(String token) {
        List<TokenRow> rows = jdbcTemplate.query(
                "SELECT username, expires_at FROM auth_token WHERE token = ?",
                (rs, rowNum) -> new TokenRow(
                        rs.getString("username"),
                        rs.getTimestamp("expires_at").toInstant()),
                token);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /** Delete a single token (logout). */
    public void delete(String token) {
        jdbcTemplate.update("DELETE FROM auth_token WHERE token = ?", token);
    }

    /** Delete every token that is past {@code now}. Returns the count removed. */
    public int deleteExpired(Instant now) {
        return jdbcTemplate.update(
                "DELETE FROM auth_token WHERE expires_at < ?",
                Timestamp.from(now));
    }
}
