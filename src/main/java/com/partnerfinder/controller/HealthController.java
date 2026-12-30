package com.partnerfinder.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Lightweight liveness endpoint used as the keep-alive target for the
 * Render free-tier web service.
 *
 * <p>Render free web services sleep after ~15 min of no inbound traffic, and
 * a sleeping JVM cannot fire {@code @Scheduled} tasks either. An external
 * uptime monitor (e.g. UptimeRobot free) pings this endpoint every ~5 min to
 * keep the service awake.
 *
 * <p>This endpoint is deliberately <b>DB-free and actuator-free</b>: it always
 * returns HTTP 200 as long as the process is up, with no health-indicator
 * checks. The Spring Actuator {@code /actuator/health} endpoint, by contrast,
 * includes a {@code db} (DataSource) health indicator and returns HTTP 503
 * (DOWN) whenever the DB check fails — even if the service is up and serving
 * requests. A 503 makes the uptime monitor report "Down" and can let the
 * service sleep, defeating the keep-alive. So keep-alive pings must target
 * this endpoint, not the actuator.
 *
 * <p>Public — no authentication required.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}
