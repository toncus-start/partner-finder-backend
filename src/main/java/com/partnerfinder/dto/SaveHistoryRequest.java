package com.partnerfinder.dto;

/** JSON body of POST /api/history: {"query":"ani","mode":"PATTERN","resultCount":3} */
public record SaveHistoryRequest(String query, String mode, int resultCount) {
}