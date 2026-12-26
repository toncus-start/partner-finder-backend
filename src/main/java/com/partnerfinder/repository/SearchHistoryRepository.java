package com.partnerfinder.repository;

import com.partnerfinder.entity.SearchHistory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;

/**
 * Data access for the "search_history" table using Spring JdbcTemplate.
 */
@Repository
public class SearchHistoryRepository {

    private static final String INSERT_SQL =
            "INSERT INTO search_history (username, query, search_mode, result_count, searched_at) " +
                    "VALUES (?, ?, ?, ?, ?)";

    private static final String FIND_BY_USER_SQL =
            "SELECT id, username, query, search_mode, result_count, searched_at " +
                    "FROM search_history WHERE username = ? ORDER BY searched_at DESC LIMIT 50";

    private static final String DELETE_BY_USER_SQL =
            "DELETE FROM search_history WHERE username = ?";

    private static final String DELETE_ONE_SQL =
            "DELETE FROM search_history WHERE id = ? AND username = ?";

    private static final String DELETE_DUPLICATE_SQL =
            "DELETE FROM search_history WHERE username = ? AND LOWER(query) = LOWER(?) " +
                    "AND LOWER(search_mode) = LOWER(?)";

    private static final RowMapper<SearchHistory> HISTORY_ROW_MAPPER = (rs, rowNum) -> new SearchHistory(
            rs.getLong("id"),
            rs.getString("username"),
            rs.getString("query"),
            rs.getString("search_mode"),
            rs.getInt("result_count"),
            rs.getTimestamp("searched_at").toLocalDateTime());

    private final JdbcTemplate jdbcTemplate;

    public SearchHistoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Inserts a new history row and populates the generated id on the passed object. */
    public SearchHistory insert(SearchHistory history) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, history.getUsername());
            ps.setString(2, history.getQuery());
            ps.setString(3, history.getSearchMode());
            ps.setInt(4, history.getResultCount());
            ps.setTimestamp(5, Timestamp.valueOf(history.getSearchedAt()));
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            history.setId(key.longValue());
        }
        return history;
    }

    public List<SearchHistory> findByUsername(String username) {
        return jdbcTemplate.query(FIND_BY_USER_SQL, HISTORY_ROW_MAPPER, username);
    }

    public int deleteByUsername(String username) {
        return jdbcTemplate.update(DELETE_BY_USER_SQL, username);
    }

    public int deleteOne(String username, Long id) {
        return jdbcTemplate.update(DELETE_ONE_SQL, id, username);
    }

    /** Removes any previous entry with the same (user, query, mode) — case-insensitive. */
    public int deleteDuplicates(String username, String query, String mode) {
        return jdbcTemplate.update(DELETE_DUPLICATE_SQL, username, query, mode);
    }
}