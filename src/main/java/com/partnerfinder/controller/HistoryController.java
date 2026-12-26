package com.partnerfinder.controller;

import com.partnerfinder.dto.SaveHistoryRequest;
import com.partnerfinder.dto.SearchHistoryDTO;
import com.partnerfinder.security.TokenStore;
import com.partnerfinder.service.SearchHistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Per-user search history. The bearer token identifies the user.
 *
 *   POST   /api/history        save one search
 *   GET    /api/history        list the 50 most recent searches
 *   DELETE /api/history        clear all
 *   DELETE /api/history/{id}   delete one entry
 */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final SearchHistoryService historyService;
    private final TokenStore tokenStore;

    public HistoryController(SearchHistoryService historyService, TokenStore tokenStore) {
        this.historyService = historyService;
        this.tokenStore = tokenStore;
    }

    /** Resolves the authenticated username from the "Authorization: Bearer <token>" header. */
    private String userFromHeader(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return tokenStore.usernameOf(authHeader.substring(7));
    }

    @PostMapping
    public ResponseEntity<SearchHistoryDTO> save(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody SaveHistoryRequest request) {

        String username = userFromHeader(authHeader);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            SearchHistoryDTO dto = historyService.save(
                    username,
                    request.query(),
                    request.mode(),
                    request.resultCount());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<SearchHistoryDTO>> list(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        String username = userFromHeader(authHeader);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(historyService.list(username));
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        String username = userFromHeader(authHeader);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        historyService.clear(username);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOne(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable("id") Long id) {

        String username = userFromHeader(authHeader);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        historyService.deleteOne(username, id);
        return ResponseEntity.noContent().build();
    }
}