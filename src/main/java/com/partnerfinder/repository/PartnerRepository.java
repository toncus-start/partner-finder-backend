package com.partnerfinder.repository;

import com.partnerfinder.entity.GenderFilter;
import com.partnerfinder.entity.Partner;
import com.partnerfinder.entity.SearchBy;
import com.partnerfinder.entity.SearchMode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PartnerRepository {

    private static final String SELECT_COLUMNS =
            "SELECT private_no, name, gender, uid, email, country, state, android_id, next_billing_date " +
                    "FROM partners ";

    private static final String UPSERT_SQL =
            "INSERT INTO partners " +
                    "(private_no, name, gender, uid, email, country, state, android_id, next_billing_date) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                    "ON CONFLICT (private_no) DO UPDATE SET " +
                    "  name              = EXCLUDED.name, " +
                    "  gender            = EXCLUDED.gender, " +
                    "  uid               = EXCLUDED.uid, " +
                    "  email             = EXCLUDED.email, " +
                    "  country           = EXCLUDED.country, " +
                    "  state             = EXCLUDED.state, " +
                    "  android_id        = EXCLUDED.android_id, " +
                    "  next_billing_date = EXCLUDED.next_billing_date";

    private static final String COUNTRIES_SQL =
            "SELECT DISTINCT country FROM partners " +
                    "WHERE country IS NOT NULL AND country <> '' ORDER BY country";

    private static final String STATES_SQL =
            "SELECT DISTINCT state FROM partners " +
                    "WHERE country = ? AND state IS NOT NULL AND state <> '' ORDER BY state";

    private static final RowMapper<Partner> PARTNER_ROW_MAPPER = (rs, rowNum) -> new Partner(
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

    private final JdbcTemplate jdbcTemplate;

    public PartnerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Partner> search(String query, SearchMode mode, SearchBy searchBy,
                                GenderFilter gender, String country, String state,
                                int page, int size) {
        QueryParts qp = buildQuery(query, mode, searchBy, gender, country, state);
        String sql = SELECT_COLUMNS + qp.where + "ORDER BY private_no LIMIT ? OFFSET ?";

        List<Object> params = new ArrayList<>(qp.params);
        params.add(size);
        params.add(page * size);

        return jdbcTemplate.query(sql, PARTNER_ROW_MAPPER, params.toArray());
    }

    public long count(String query, SearchMode mode, SearchBy searchBy,
                      GenderFilter gender, String country, String state) {
        QueryParts qp = buildQuery(query, mode, searchBy, gender, country, state);
        String sql = "SELECT COUNT(*) FROM partners " + qp.where;

        Long result = jdbcTemplate.queryForObject(sql, Long.class, qp.params.toArray());
        return result == null ? 0L : result;
    }

    public List<String> findDistinctCountries() {
        return jdbcTemplate.queryForList(COUNTRIES_SQL, String.class);
    }

    public List<String> findDistinctStates(String country) {
        return jdbcTemplate.queryForList(STATES_SQL, String.class, country);
    }

    public void upsert(Partner p) {
        jdbcTemplate.update(UPSERT_SQL,
                p.getPrivateNo(),
                p.getName(),
                normalizeGender(p.getGender()),
                p.getUid(),
                p.getEmail(),
                p.getCountry(),
                p.getState(),
                p.getAndroidId(),
                p.getNextBillingDate() != null ? Timestamp.valueOf(p.getNextBillingDate()) : null);
    }

    private record QueryParts(String where, List<Object> params) {}

    private QueryParts buildQuery(String query, SearchMode mode, SearchBy searchBy,
                                  GenderFilter gender, String country, String state) {
        List<String> conditions = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            String q = query.trim();
            SearchMode effective = (mode == null) ? SearchMode.PATTERN : mode;

            if (searchBy == SearchBy.PRIVATE_NO) {
                switch (effective) {
                    case EXACT, EXACT_IGNORE_CASE -> {
                        try {
                            int num = Integer.parseInt(q);
                            conditions.add("private_no = ?");
                            params.add(num);
                        } catch (NumberFormatException e) {
                            conditions.add("1 = 0");
                        }
                    }
                    case PREFIX -> {
                        conditions.add("CAST(private_no AS TEXT) LIKE ? || '%'");
                        params.add(q);
                    }
                    case PATTERN -> {
                        conditions.add("CAST(private_no AS TEXT) LIKE '%' || ? || '%'");
                        params.add(q);
                    }
                }
            } else {
                String column = (searchBy == SearchBy.EMAIL) ? "email" : "name";

                switch (effective) {
                    case EXACT -> {
                        conditions.add(column + " = ?");
                        params.add(q);
                    }
                    case EXACT_IGNORE_CASE -> {
                        conditions.add("LOWER(" + column + ") = LOWER(?)");
                        params.add(q);
                    }
                    case PREFIX -> {
                        conditions.add(column + " ILIKE ? || '%'");
                        params.add(q);
                    }
                    case PATTERN -> {
                        conditions.add(column + " ILIKE '%' || ? || '%'");
                        params.add(q);
                    }
                }
            }
        }

        if (gender != null) {
            conditions.add("LOWER(gender) = LOWER(?)");
            params.add(gender.name());
        }

        if (country != null && !country.isBlank()) {
            conditions.add("country = ?");
            params.add(country);
        }

        if (state != null && !state.isBlank()) {
            conditions.add("state = ?");
            params.add(state);
        }

        String where = conditions.isEmpty()
                ? ""
                : "WHERE " + String.join(" AND ", conditions) + " ";

        return new QueryParts(where, params);
    }

    private static String normalizeGender(String raw) {
        if (raw == null) {
            return "Unknown";
        }
        String v = raw.trim();
        if (v.equalsIgnoreCase("male")) {
            return "Male";
        }
        if (v.equalsIgnoreCase("female")) {
            return "Female";
        }
        return "Unknown";
    }
}