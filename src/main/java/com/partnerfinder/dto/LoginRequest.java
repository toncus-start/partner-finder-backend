package com.partnerfinder.dto;

/** JSON body of POST /api/auth/login: {"username":"admin","password":"admin123"} */
public record LoginRequest(String username, String password) {
}
