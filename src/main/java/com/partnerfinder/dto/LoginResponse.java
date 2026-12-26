package com.partnerfinder.dto;

/** JSON response of the auth endpoints. */
public record LoginResponse(boolean success, String message, String token, String username) {
}
