package com.partnerfinder.entity;

/**
 * Optional gender filter. Null return from {@link #from(String)} means "no filter".
 */
public enum GenderFilter {

    MALE,
    FEMALE,
    UNKNOWN;

    public static GenderFilter from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return GenderFilter.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}