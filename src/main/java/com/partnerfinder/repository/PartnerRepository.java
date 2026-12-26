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
import java.util.Optional;

@Repository
public class PartnerRepository {

    private static final String SELECT_COLUMNS =
            "SELECT private_no, name, gender, uid, email, country, state, android_id, next_billing_date, age, interests, search_names, photo_url " +
                    "FROM partners ";

    private static final String UPSERT_SQL =
            "INSERT INTO partners " +
                    "(private_no, name, gender, uid, email, country, state, android_id, next_billing_date, age, interests, photo_url) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                    "ON CONFLICT (private_no) DO UPDATE SET " +
                    "  name              = EXCLUDED.name, " +
                    "  gender            = EXCLUDED.gender, " +
                    "  uid               = EXCLUDED.uid, " +
                    "  email             = EXCLUDED.email, " +
                    "  country           = EXCLUDED.country, " +
                    "  state             = EXCLUDED.state, " +
                    "  android_id        = EXCLUDED.android_id, " +
                    "  next_billing_date = EXCLUDED.next_billing_date, " +
                    "  age               = COALESCE(EXCLUDED.age, partners.age), " +
                    "  interests         = COALESCE(EXCLUDED.interests, partners.interests), " +
                    "  photo_url         = EXCLUDED.photo_url";

    private static final String COUNTRIES_SQL =
            "SELECT DISTINCT country FROM partners " +
                    "WHERE country IS NOT NULL AND country <> '' ORDER BY country";

    private static final String STATES_SQL =
            "SELECT DISTINCT state FROM partners " +
                    "WHERE country = ? AND state IS NOT NULL AND state <> '' ORDER BY state";

    // Distinct ages present in the partners table, for the range-picker UI.
    private static final String AGES_SQL =
            "SELECT DISTINCT age FROM partners WHERE age IS NOT NULL ORDER BY age";

    // Distinct individual interest tags, split out of the comma-separated "interests" column.
    private static final String INTERESTS_SQL =
            "SELECT DISTINCT trim(tag) AS interest " +
                    "FROM partners, unnest(string_to_array(interests, ',')) AS tag " +
                    "WHERE interests IS NOT NULL AND trim(tag) <> '' " +
                    "ORDER BY interest";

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
        p.setAge(rs.getObject("age", Integer.class));
        p.setInterests(rs.getString("interests"));
        p.setSearchNames(rs.getString("search_names"));
        p.setPhotoUrl(rs.getString("photo_url"));
        return p;
    };

    private final JdbcTemplate jdbcTemplate;

    public PartnerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Partner> search(String query, SearchMode mode, SearchBy searchBy,
                                GenderFilter gender, String country, String state,
                                Integer minAge, Integer maxAge, String interests,
                                int page, int size) {
        QueryParts qp = buildQuery(query, mode, searchBy, gender, country, state, minAge, maxAge, interests);
        String sql = SELECT_COLUMNS + qp.where + "ORDER BY private_no LIMIT ? OFFSET ?";

        List<Object> params = new ArrayList<>(qp.params);
        params.add(size);
        params.add(page * size);

        return jdbcTemplate.query(sql, PARTNER_ROW_MAPPER, params.toArray());
    }

    public long count(String query, SearchMode mode, SearchBy searchBy,
                      GenderFilter gender, String country, String state,
                      Integer minAge, Integer maxAge, String interests) {
        QueryParts qp = buildQuery(query, mode, searchBy, gender, country, state, minAge, maxAge, interests);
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

    public List<String> findDistinctInterests() {
        return jdbcTemplate.queryForList(INTERESTS_SQL, String.class);
    }

    public List<Integer> findDistinctAges() {
        return jdbcTemplate.queryForList(AGES_SQL, Integer.class);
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
                p.getNextBillingDate() != null ? Timestamp.valueOf(p.getNextBillingDate()) : null,
                p.getAge(),
                p.getInterests(),
                p.getPhotoUrl());
    }

    /** The current display name of a partner, or null if no row exists. */
    public String findNameByPrivateNo(int privateNo) {
        List<String> names = jdbcTemplate.queryForList(
                "SELECT name FROM partners WHERE private_no = ?", String.class, privateNo);
        return names.isEmpty() ? null : names.get(0);
    }

    /** The highest private_no present, or 0 when the table is empty. */
    public int maxPrivateNo() {
        Integer max = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(private_no), 0) FROM partners", Integer.class);
        return max == null ? 0 : max;
    }

    /**
     * The next batch of existing partner private_nos to backfill, in ascending
     * order, strictly greater than {@code afterPrivateNo}. Iterates only over
     * rows that actually exist (no gap scans). Returns empty when done.
     */
    public List<Integer> findPrivateNosForBackfill(int afterPrivateNo, int limit) {
        return jdbcTemplate.queryForList(
                "SELECT private_no FROM partners WHERE private_no > ? ORDER BY private_no LIMIT ?",
                Integer.class, afterPrivateNo, limit);
    }

    public Optional<Partner> findByPrivateNo(int privateNo) {
        List<Partner> rows = jdbcTemplate.query(
                SELECT_COLUMNS + "WHERE private_no = ?", PARTNER_ROW_MAPPER, privateNo);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /**
     * Record a previous display name as an alias. Idempotent: re-recording
     * the same alias for the same partner is a no-op.
     */
    public void recordAlias(int privateNo, String alias) {
        if (alias == null || alias.isBlank()) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO aliases (private_no, alias) VALUES (?, ?) "
                        + "ON CONFLICT (private_no, alias) DO NOTHING",
                privateNo, alias.trim());
    }

    /**
     * Recompute the denormalized {@code search_names} column for a partner:
     * its current name plus every alias, comma-joined and de-duplicated.
     */
    public void refreshSearchNames(int privateNo) {
        jdbcTemplate.update(
                "UPDATE partners p SET search_names = ("
                        + "  SELECT string_agg(DISTINCT t, ',' ORDER BY t) FROM ("
                        + "    SELECT name AS t FROM partners p2 WHERE p2.private_no = p.private_no"
                        + "    UNION ALL"
                        + "    SELECT alias AS t FROM aliases a WHERE a.private_no = p.private_no"
                        + "  ) s"
                        + ") WHERE p.private_no = ?",
                privateNo);
    }

    private record QueryParts(String where, List<Object> params) {}

    private QueryParts buildQuery(String query, SearchMode mode, SearchBy searchBy,
                                  GenderFilter gender, String country, String state,
                                  Integer minAge, Integer maxAge, String interests) {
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
                // Name searches also match the denormalized search_names index, so a
                // partner keeps matching after its display name changed (old names
                // live in search_names). Email searches stay on the email column only.
                List<String> columns = (searchBy == SearchBy.EMAIL)
                        ? List.of("email")
                        : List.of("name", "search_names");

                List<String> parts = new ArrayList<>();
                for (String column : columns) {
                    parts.add(switch (effective) {
                        case EXACT -> column + " = ?";
                        case EXACT_IGNORE_CASE -> "LOWER(" + column + ") = LOWER(?)";
                        case PREFIX -> column + " ILIKE ? || '%'";
                        case PATTERN -> column + " ILIKE '%' || ? || '%'";
                    });
                    params.add(q);
                }
                if (parts.size() == 1) {
                    conditions.add(parts.get(0));
                } else {
                    conditions.add("(" + String.join(" OR ", parts) + ")");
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

        // Age range (inclusive on both ends). Either bound is optional.
        if (minAge != null) {
            conditions.add("age >= ?");
            params.add(minAge);
        }
        if (maxAge != null) {
            conditions.add("age <= ?");
            params.add(maxAge);
        }

        // Interests: a comma-separated list of keywords. A partner matches if it
        // has ANY of the listed interests (case-insensitive substring match).
        // The OR-group is wrapped in parentheses so it composites correctly with
        // the other AND-ed filters.
        if (interests != null && !interests.isBlank()) {
            String[] tokens = interests.split(",");
            List<String> interestConditions = new ArrayList<>();
            for (String raw : tokens) {
                String token = raw.trim();
                if (!token.isEmpty()) {
                    interestConditions.add("interests ILIKE '%' || ? || '%'");
                    params.add(token);
                }
            }
            if (!interestConditions.isEmpty()) {
                conditions.add("(" + String.join(" OR ", interestConditions) + ")");
            }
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