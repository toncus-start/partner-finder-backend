package com.partnerfinder.repository;

import com.partnerfinder.entity.Partner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FavouriteRepository {

    private static final String INSERT_SQL =
            "INSERT INTO favourites (username, private_no) VALUES (?, ?) " +
                    "ON CONFLICT (username, private_no) DO NOTHING";

    private static final String DELETE_SQL =
            "DELETE FROM favourites WHERE username = ? AND private_no = ?";

    private static final String IDS_SQL =
            "SELECT private_no FROM favourites WHERE username = ? ORDER BY created_at DESC";

    private static final String PARTNERS_SQL =
            "SELECT p.private_no, p.name, p.gender, p.uid, p.email, p.country, p.state, " +
                    "p.android_id, p.next_billing_date, p.photo_url " +
                    "FROM favourites f JOIN partners p ON p.private_no = f.private_no " +
                    "WHERE f.username = ? ORDER BY f.created_at DESC";

    private static final RowMapper<Partner> PARTNER_ROW_MAPPER = (rs, rowNum) -> {
        Partner p = new Partner(
                rs.getInt("private_no"),
                rs.getString("name"),
                normalizeGender(rs.getString("gender")),
                rs.getString("uid"),
                rs.getString("email"),
                rs.getString("country"),
                rs.getString("state"),
                rs.getString("android_id"),
                rs.getTimestamp("next_billing_date") != null
                        ? rs.getTimestamp("next_billing_date").toLocalDateTime()
                        : null);
        p.setPhotoUrl(rs.getString("photo_url"));
        return p;
    };

    private final JdbcTemplate jdbcTemplate;

    public FavouriteRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void add(String username, int privateNo) {
        jdbcTemplate.update(INSERT_SQL, username, privateNo);
    }

    public void remove(String username, int privateNo) {
        jdbcTemplate.update(DELETE_SQL, username, privateNo);
    }

    public List<Integer> findPrivateNos(String username) {
        return jdbcTemplate.queryForList(IDS_SQL, Integer.class, username);
    }

    public List<Partner> findPartners(String username) {
        return jdbcTemplate.query(PARTNERS_SQL, PARTNER_ROW_MAPPER, username);
    }

    private static String normalizeGender(String raw) {
        if (raw == null) return "Unknown";
        String v = raw.trim();
        if (v.equalsIgnoreCase("male")) return "Male";
        if (v.equalsIgnoreCase("female")) return "Female";
        return "Unknown";
    }
}