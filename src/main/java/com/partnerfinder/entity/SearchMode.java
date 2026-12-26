package com.partnerfinder.entity;

/**
 * How a name search should be matched against the partners table.
 * The client sends one of these strings in the "mode" query parameter.
 */
public enum SearchMode {

    /** Exact match, case sensitive.                       name = :q           */
    EXACT,

    /** Exact match, case insensitive.                     LOWER(name) = LOWER(:q) */
    EXACT_IGNORE_CASE,

    /** Case-insensitive "starts with".                    name ILIKE :q || '%' */
    PREFIX,

    /** Case-insensitive "contains anywhere" (the original behaviour). */
    PATTERN;

    /** Lenient parser — unknown or blank input falls back to PATTERN. */
    public static SearchMode from(String value) {
        if (value == null || value.isBlank()) {
            return PATTERN;
        }
        try {
            return SearchMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return PATTERN;
        }
    }
}