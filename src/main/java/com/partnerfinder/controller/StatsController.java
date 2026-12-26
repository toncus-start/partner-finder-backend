package com.partnerfinder.controller;

import com.partnerfinder.dto.ActiveUsersResponse;
import com.partnerfinder.service.ActiveUsersService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final ActiveUsersService activeUsersService;

    public StatsController(ActiveUsersService activeUsersService) {
        this.activeUsersService = activeUsersService;
    }

    @GetMapping("/active-users")
    public ResponseEntity<ActiveUsersResponse> activeUsers() {
        return ResponseEntity.ok(activeUsersService.getActiveUsers());
    }
}