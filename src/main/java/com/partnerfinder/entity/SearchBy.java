package com.partnerfinder.entity;

public enum SearchBy {

    NAME,
    EMAIL,
    PRIVATE_NO;

    public static SearchBy from(String value) {
        if (value == null || value.isBlank()) {
            return NAME;
        }
        try {
            return SearchBy.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return NAME;
        }
    }
}