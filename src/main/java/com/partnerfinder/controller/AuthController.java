package com.partnerfinder.controller;

import com.partnerfinder.dto.LoginRequest;
import com.partnerfinder.dto.LoginResponse;
import com.partnerfinder.security.TokenStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * POST /api/auth/login  -> validates credentials, returns a bearer token
 * POST /api/auth/logout -> revokes the bearer token
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenStore tokenStore;

    @Value("${app.auth.token-validity:PT12H}")
    private Duration tokenValidity;

    public AuthController(AuthenticationManager authenticationManager, TokenStore tokenStore) {
        this.authenticationManager = authenticationManager;
        this.tokenStore = tokenStore;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        try {
            // Checks username/password against the hardcoded in-memory user
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));

            String token = tokenStore.issue(request.username(), tokenValidity);
            return ResponseEntity.ok(new LoginResponse(true, "Login successful", token, request.username()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(false, "Invalid credentials", null, null));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<LoginResponse> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            tokenStore.revoke(authHeader.substring(7));
        }
        return ResponseEntity.ok(new LoginResponse(true, "Logged out successfully", null, null));
    }
}
