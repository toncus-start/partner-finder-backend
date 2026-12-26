package com.partnerfinder.controller;

import com.partnerfinder.dto.PartnerDTO;
import com.partnerfinder.security.TokenStore;
import com.partnerfinder.service.FavouriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/favourites")
public class FavouriteController {

    private final FavouriteService favouriteService;
    private final TokenStore tokenStore;

    public FavouriteController(FavouriteService favouriteService, TokenStore tokenStore) {
        this.favouriteService = favouriteService;
        this.tokenStore = tokenStore;
    }

    private String userFromHeader(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return tokenStore.usernameOf(authHeader.substring(7));
    }

    @GetMapping
    public ResponseEntity<List<PartnerDTO>> list(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String username = userFromHeader(authHeader);
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(favouriteService.list(username));
    }

    @GetMapping("/ids")
    public ResponseEntity<List<Integer>> ids(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String username = userFromHeader(authHeader);
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(favouriteService.ids(username));
    }

    @PostMapping("/{privateNo}")
    public ResponseEntity<Void> add(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable("privateNo") int privateNo) {
        String username = userFromHeader(authHeader);
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        favouriteService.add(username, privateNo);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{privateNo}")
    public ResponseEntity<Void> remove(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable("privateNo") int privateNo) {
        String username = userFromHeader(authHeader);
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        favouriteService.remove(username, privateNo);
        return ResponseEntity.noContent().build();
    }
}