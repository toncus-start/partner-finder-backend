package com.partnerfinder.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * HTTP client for the OpenTalk backend ({@code core.opentalk.club}).
 *
 * <p>Ports the token + request logic from the manual Playwright script:
 * Google id_token login, refresh-token reuse, 401/403 forced refresh,
 * and exponential-backoff retries on 5xx / network errors.
 *
 * <p>Auth strategy (per the agreed plan): rely on the OpenTalk refresh
 * token; only fall back to a fresh Google id_token login when the refresh
 * itself fails. The Google id_token is read from config/env and is never
 * logged.
 */
@Component
public class OpenTalkClient {

    private static final Logger log = LoggerFactory.getLogger(OpenTalkClient.class);

    private static final long REFRESH_SAFETY_WINDOW_SEC = 60;
    private static final int MAX_RETRIES = 4;
    private static final long RETRY_BASE_MS = 500;
    private static final String USER_AGENT = "Dart/3.12 (dart:io)";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.opentalk.base-url:https://core.opentalk.club}")
    private String baseUrl;

    @Value("${app.opentalk.build-number:248}")
    private int buildNumber;

    @Value("${app.opentalk.google-id-token:}")
    private String googleIdToken;

    @Value("${app.opentalk.login-display-name:Ankit Tech}")
    private String loginDisplayName;

    @Value("${app.opentalk.login-email:anku543210@gmail.com}")
    private String loginEmail;

    @Value("${app.opentalk.login-android-id:9c4398a49f676268}")
    private String loginAndroidId;

    @Value("${app.opentalk.login-photo-url:}")
    private String loginPhotoUrl;

    // Token state — guarded by synchronized methods.
    private String accessToken;
    private String refreshToken;
    private long accessTokenExpiresAtEpochSec;

    public OpenTalkClient(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(20))
                .build();
    }

    /** True when a Google id_token has been configured. */
    public boolean hasGoogleIdToken() {
        return googleIdToken != null && !googleIdToken.isBlank();
    }

    // ------------------------------------------------------------------
    // Token management
    // ------------------------------------------------------------------

    public synchronized String getAccessToken() {
        long now = Instant.now().getEpochSecond();
        if (accessToken == null || now >= accessTokenExpiresAtEpochSec - REFRESH_SAFETY_WINDOW_SEC) {
            ensureFresh();
        }
        return accessToken;
    }

    public synchronized void forceRefresh() {
        accessToken = null;
        ensureFresh();
    }

    private synchronized void ensureFresh() {
        if (refreshToken != null && !refreshToken.isBlank()) {
            try {
                doRefresh();
                return;
            } catch (Exception e) {
                log.warn("OpenTalk refresh failed, falling back to id_token login: {}", e.getMessage());
                refreshToken = null;
                accessToken = null;
            }
        }
        doLogin();
    }

    private void doRefresh() {
        String url = baseUrl + "/auth/v2/refresh";
        Map<String, Object> body = new HashMap<>();
        body.put("refreshToken", refreshToken);

        RawResponse r = postJson(url, body, null);
        if (r.status() != 200) {
            throw new OpenTalkException("refresh HTTP " + r.status());
        }
        Map<?, ?> json = r.json();
        String newAccess = str(json.get("accessToken"));
        String newRefresh = str(json.get("refreshToken"));
        if (newAccess == null || newAccess.isBlank()) {
            throw new OpenTalkException("refresh response had no accessToken");
        }
        accessToken = newAccess;
        if (newRefresh != null && !newRefresh.isBlank()) {
            refreshToken = newRefresh;
        }
        Long exp = decodeJwtExp(accessToken);
        accessTokenExpiresAtEpochSec = exp != null
                ? exp
                : Instant.now().getEpochSecond() + asLong(json.get("expiresIn"), 900);
        log.info("OpenTalk access token refreshed (expires in ~{}s)",
                accessTokenExpiresAtEpochSec - Instant.now().getEpochSecond());
    }

    private void doLogin() {
        if (!hasGoogleIdToken()) {
            throw new OpenTalkException(
                    "OPENTALK_GOOGLE_ID_TOKEN is not configured — cannot log in to OpenTalk");
        }
        Long idExp = decodeJwtExp(googleIdToken);
        if (idExp != null && Instant.now().getEpochSecond() >= idExp) {
            throw new OpenTalkException(
                    "Google id_token has expired — set a fresh OPENTALK_GOOGLE_ID_TOKEN");
        }

        String url = baseUrl + "/auth/v3/login";
        Map<String, Object> body = new HashMap<>();
        body.put("country", "Unknown");
        body.put("state", "Unknown");
        body.put("display_name", loginDisplayName);
        body.put("gender", "unknown");
        body.put("email", loginEmail);
        body.put("android_id", loginAndroidId);
        body.put("device_id", loginAndroidId);
        if (loginPhotoUrl != null && !loginPhotoUrl.isBlank()) {
            body.put("photo_url", loginPhotoUrl);
        }
        body.put("buildNumber", buildNumber);
        body.put("id_token", googleIdToken);

        RawResponse r = postJson(url, body, null);
        if (r.status() != 200) {
            throw new OpenTalkException("login HTTP " + r.status());
        }
        Map<?, ?> json = r.json();
        String refresh = firstNonBlank(str(json.get("refreshToken")), str(json.get("token")));
        String access = firstNonBlank(str(json.get("accessToken")), str(json.get("token")));
        if (refresh == null) {
            throw new OpenTalkException("login response had no refresh token");
        }
        refreshToken = refresh;
        accessToken = access;
        Long exp = decodeJwtExp(accessToken);
        accessTokenExpiresAtEpochSec = exp != null
                ? exp
                : Instant.now().getEpochSecond() + 900;
        log.info("OpenTalk logged in via Google id_token");
    }

    // ------------------------------------------------------------------
    // API calls
    // ------------------------------------------------------------------

    /**
     * Look up a user by private number.
     *
     * @return the user when found; {@link Optional#empty()} when OpenTalk
     *         definitively reports "no user found" (terminal).
     * @throws OpenTalkException on auth-dead or exhausted transient errors.
     */
    public Optional<LookupUser> lookupUser(int privateNumber) {
        String url = baseUrl + "/v1/users/lookup";
        Map<String, Object> body = new HashMap<>();
        body.put("private_number", String.valueOf(privateNumber));
        body.put("query", String.valueOf(privateNumber));
        body.put("buildNumber", buildNumber);

        RawResponse r = callWithRetry(url, body, "lookup " + privateNumber);
        if (r.status() == 200 && r.json() != null && "ok".equals(str(r.json().get("status")))) {
            Object users = r.json().get("users");
            if (users instanceof List<?> list && !list.isEmpty()) {
                Map<?, ?> u = (Map<?, ?>) list.get(0);
                return Optional.of(new LookupUser(
                        str(u.get("uid")),
                        str(u.get("display_name")),
                        str(u.get("share_code")),
                        str(u.get("user_number")),
                        u.get("is_following") instanceof Boolean b ? b : null));
            }
            return Optional.empty(); // definitive "no user"
        }
        throw new OpenTalkException("lookup " + privateNumber + " failed: HTTP " + r.status());
    }

    /**
     * Fetch a user's full profile by uid.
     *
     * @throws OpenTalkException on auth-dead or exhausted transient errors.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getProfile(String uid) {
        String url = baseUrl + "/sendGetOtherUserProfile";
        Map<String, Object> body = new HashMap<>();
        body.put("uid", uid);
        body.put("buildNumber", buildNumber);

        RawResponse r = callWithRetry(url, body, "profile " + uid);
        if (r.status() == 200 && r.json() != null) {
            return r.json();
        }
        throw new OpenTalkException("profile " + uid + " failed: HTTP " + r.status());
    }

    // ------------------------------------------------------------------
    // HTTP plumbing
    // ------------------------------------------------------------------

    private record RawResponse(int status, Map<String, Object> json) {
    }

    private RawResponse callWithRetry(String url, Map<String, Object> body, String label) {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                String token = getAccessToken();
                RawResponse r = postJson(url, body, token);

                if (r.status() == 401 || r.status() == 403) {
                    log.warn("{}: got {}, forcing refresh", label, r.status());
                    forceRefresh();
                    token = getAccessToken();
                    r = postJson(url, body, token);
                    if (r.status() == 401 || r.status() == 403) {
                        throw new OpenTalkException(
                                "OpenTalk auth dead after refresh (" + label + ")");
                    }
                }

                if (r.status() >= 500 && attempt < MAX_RETRIES) {
                    long wait = RETRY_BASE_MS * (1L << (attempt - 1));
                    log.warn("{}: HTTP {}, retry {}/{} in {}ms", label, r.status(), attempt, MAX_RETRIES, wait);
                    sleep(wait);
                    continue;
                }
                return r;
            } catch (RestClientException e) {
                if (attempt >= MAX_RETRIES) {
                    throw new OpenTalkException(
                            "OpenTalk client error after retries (" + label + "): " + e.getMessage(), e);
                }
                long wait = RETRY_BASE_MS * (1L << (attempt - 1));
                log.warn("{}: client error, retry {}/{} in {}ms — {}",
                        label, attempt, MAX_RETRIES, wait, e.getMessage());
                sleep(wait);
            }
        }
        throw new OpenTalkException("OpenTalk request failed after retries (" + label + ")");
    }

    private RawResponse postJson(String url, Map<String, Object> body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("user-agent", USER_AGENT);
        headers.set("x-android-build-number", String.valueOf(buildNumber));
        if (token != null) {
            headers.set("authorization", "Bearer " + token);
        }
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<Map> res = restTemplate.postForEntity(url, entity, Map.class);
            return new RawResponse(res.getStatusCode().value(), res.getBody());
        } catch (HttpStatusCodeException e) {
            // 4xx/5xx: surface the status + parsed body so callWithRetry can act on it.
            return new RawResponse(e.getStatusCode().value(), parseBody(e.getResponseBodyAsString()));
        }
    }

    private Map<String, Object> parseBody(String raw) {
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(raw, new com.fasterxml.jackson.core.type.TypeReference<>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }

    /** Decode the {@code exp} claim from a JWT's payload, or null if undecodable. */
    private static Long decodeJwtExp(String token) {
        if (token == null) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(parts[1]);
            Map<?, ?> claims = new ObjectMapper().readValue(payload, Map.class);
            Object exp = claims.get("exp");
            return exp instanceof Number n ? n.longValue() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        if (b != null && !b.isBlank()) {
            return b;
        }
        return null;
    }

    private static long asLong(Object o, long fallback) {
        if (o instanceof Number n) {
            return n.longValue();
        }
        try {
            return o == null ? fallback : Long.parseLong(String.valueOf(o));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
