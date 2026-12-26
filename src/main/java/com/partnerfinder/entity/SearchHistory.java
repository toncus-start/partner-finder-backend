package com.partnerfinder.entity;

import java.time.LocalDateTime;

/**
 * One row of the "search_history" table, mapped manually with JdbcTemplate
 * (no JPA/Hibernate involved — same style as Partner).
 */
public class SearchHistory {

    private Long id;
    private String username;
    private String query;
    private String searchMode;
    private int resultCount;
    private LocalDateTime searchedAt;

    public SearchHistory() {
    }

    public SearchHistory(Long id, String username, String query,
                         String searchMode, int resultCount,
                         LocalDateTime searchedAt) {
        this.id = id;
        this.username = username;
        this.query = query;
        this.searchMode = searchMode;
        this.resultCount = resultCount;
        this.searchedAt = searchedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public String getSearchMode() {
        return searchMode;
    }

    public void setSearchMode(String searchMode) {
        this.searchMode = searchMode;
    }

    public int getResultCount() {
        return resultCount;
    }

    public void setResultCount(int resultCount) {
        this.resultCount = resultCount;
    }

    public LocalDateTime getSearchedAt() {
        return searchedAt;
    }

    public void setSearchedAt(LocalDateTime searchedAt) {
        this.searchedAt = searchedAt;
    }

    @Override
    public String toString() {
        return "SearchHistory{id=" + id + ", username='" + username +
                "', query='" + query + "', searchMode='" + searchMode +
                "', resultCount=" + resultCount + ", searchedAt=" + searchedAt + "}";
    }
}