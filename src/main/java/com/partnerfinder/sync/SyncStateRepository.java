package com.partnerfinder.sync;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Reads/writes the singleton {@code sync_state} row using JdbcTemplate
 * (consistent with the rest of the project — no JPA).
 */
@Repository
public class SyncStateRepository {

    private static final int SINGLETON_ID = 1;

    private static final RowMapper<SyncState> MAPPER = (rs, rowNum) -> {
        SyncState s = new SyncState();
        s.setId(rs.getLong("id"));
        s.setLastSyncedPrivateNo(rs.getInt("last_synced_private_no"));
        Timestamp at = rs.getTimestamp("last_sync_at");
        s.setLastSyncAt(at != null ? at.toLocalDateTime() : null);
        s.setLastError(rs.getString("last_error"));
        s.setRowsSyncedTotal(rs.getInt("rows_synced_total"));
        s.setStatus(rs.getString("status"));
        s.setBackfillCursor(rs.getInt("backfill_cursor"));
        s.setBackfillDone(rs.getBoolean("backfill_done"));
        return s;
    };

    private final JdbcTemplate jdbcTemplate;

    public SyncStateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Load the singleton row, creating it if it somehow does not exist yet. */
    public SyncState load() {
        jdbcTemplate.update(
                "INSERT INTO sync_state (id, status) VALUES (?, 'idle') ON CONFLICT (id) DO NOTHING",
                SINGLETON_ID);
        return jdbcTemplate.queryForObject(
                "SELECT id, last_synced_private_no, last_sync_at, last_error, "
                        + "rows_synced_total, status, backfill_cursor, backfill_done "
                        + "FROM sync_state WHERE id = ?",
                MAPPER, SINGLETON_ID);
    }

    /** Persist the singleton row (upsert on id). */
    public void save(SyncState s) {
        jdbcTemplate.update(
                "INSERT INTO sync_state "
                        + "(id, last_synced_private_no, last_sync_at, last_error, rows_synced_total, status, "
                        + "  backfill_cursor, backfill_done) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                        + "ON CONFLICT (id) DO UPDATE SET "
                        + "  last_synced_private_no = EXCLUDED.last_synced_private_no, "
                        + "  last_sync_at          = EXCLUDED.last_sync_at, "
                        + "  last_error            = EXCLUDED.last_error, "
                        + "  rows_synced_total     = EXCLUDED.rows_synced_total, "
                        + "  status                = EXCLUDED.status, "
                        + "  backfill_cursor       = EXCLUDED.backfill_cursor, "
                        + "  backfill_done         = EXCLUDED.backfill_done",
                s.getId(),
                s.getLastSyncedPrivateNo(),
                s.getLastSyncAt() != null ? Timestamp.valueOf(s.getLastSyncAt()) : null,
                s.getLastError(),
                s.getRowsSyncedTotal(),
                s.getStatus(),
                s.getBackfillCursor(),
                s.isBackfillDone());
    }
}
