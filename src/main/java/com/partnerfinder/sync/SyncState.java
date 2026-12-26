package com.partnerfinder.sync;

import java.time.LocalDateTime;

/**
 * Mirrors the singleton {@code sync_state} row (id = 1) that tracks the
 * nightly scan cursor. Keeping the cursor in the DB makes the job
 * crash-safe: a run that dies mid-way resumes from {@link #lastSyncedPrivateNo}.
 */
public class SyncState {

    private long id;
    private int lastSyncedPrivateNo;
    private LocalDateTime lastSyncAt;
    private String lastError;
    private int rowsSyncedTotal;
    private String status;
    private int backfillCursor;
    private boolean backfillDone;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getLastSyncedPrivateNo() {
        return lastSyncedPrivateNo;
    }

    public void setLastSyncedPrivateNo(int lastSyncedPrivateNo) {
        this.lastSyncedPrivateNo = lastSyncedPrivateNo;
    }

    public LocalDateTime getLastSyncAt() {
        return lastSyncAt;
    }

    public void setLastSyncAt(LocalDateTime lastSyncAt) {
        this.lastSyncAt = lastSyncAt;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public int getRowsSyncedTotal() {
        return rowsSyncedTotal;
    }

    public void setRowsSyncedTotal(int rowsSyncedTotal) {
        this.rowsSyncedTotal = rowsSyncedTotal;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getBackfillCursor() {
        return backfillCursor;
    }

    public void setBackfillCursor(int backfillCursor) {
        this.backfillCursor = backfillCursor;
    }

    public boolean isBackfillDone() {
        return backfillDone;
    }

    public void setBackfillDone(boolean backfillDone) {
        this.backfillDone = backfillDone;
    }
}
