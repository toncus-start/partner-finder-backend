package com.partnerfinder.dto;

/**
 * Result of a manual {@code POST /api/sync/run} trigger.
 *
 * @param mode          the mode that ran ("forward", "backfill", "both")
 * @param status        "ok" on completion, "error" if it stopped on a failure
 * @param scannedRange  human-readable range/batch that was processed
 * @param processed     total private numbers attempted
 * @param synced        users found and upserted into the partners table
 * @param missed        numbers that came back "no user found"
 * @param errors        numbers that failed (auth/transient) — run stops on the first
 * @param durationMs    elapsed time of this run
 * @param message       error detail when status is "error", otherwise empty
 */
public record SyncRunResponse(
        String mode,
        String status,
        String scannedRange,
        int processed,
        int synced,
        int missed,
        int errors,
        long durationMs,
        String message
) {
}
