package com.partnerfinder.service;

import com.partnerfinder.dto.ActiveUsersResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Service
public class ActiveUsersService {

    private static final Logger log = LoggerFactory.getLogger(ActiveUsersService.class);

    private final RestTemplate restTemplate;

    @Value("${app.opentalk.base-url:https://core.opentalk.club}")
    private String baseUrl;

    @Value("${app.opentalk.uid:cKFx6dhTPhKj9QPlmGiVS}")
    private String uid;

    @Value("${app.opentalk.build-number:248}")
    private int buildNumber;

    @Value("${app.opentalk.cache-ttl-seconds:300}")
    private long cacheTtlSeconds;

    private volatile ActiveUsersResponse cached;
    private volatile Instant cachedAt;

    public ActiveUsersService(RestTemplateBuilder builder) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(20))
                .build();
    }

    @SuppressWarnings("unchecked")
    public ActiveUsersResponse getActiveUsers() {
        if (cached != null && cachedAt != null
                && Duration.between(cachedAt, Instant.now()).getSeconds() < cacheTtlSeconds) {
            return cached;
        }

        try {
            String url = baseUrl + "/sendGetOtherUserProfile";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of("uid", uid, "buildNumber", buildNumber);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            Map<?, ?> json = response.getBody();

            int count = 0;
            if (json != null && json.get("active_users") != null) {
                count = Integer.parseInt(String.valueOf(json.get("active_users")));
            }

            ActiveUsersResponse fresh = new ActiveUsersResponse(count, Instant.now().toString());
            cached = fresh;
            cachedAt = Instant.now();
            return fresh;
        } catch (Exception e) {
            log.warn("Active users fetch failed: {}", e.getMessage());
            if (cached != null) {
                return cached;
            }
            return new ActiveUsersResponse(0, Instant.now().toString());
        }
    }
}