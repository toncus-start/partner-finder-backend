package com.partnerfinder.dto;

import java.time.LocalDateTime;

/**
 * JSON shape returned by GET /api/history:
 * {"id":42,"query":"ani","mode":"PATTERN","resultCount":3,"searchedAt":"2024-01-01T12:00:00"}
 */
public record SearchHistoryDTO(Long id, String query, String mode, int resultCount, LocalDateTime searchedAt) {
}