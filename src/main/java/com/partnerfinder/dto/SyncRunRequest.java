package com.partnerfinder.dto;

/**
 * Body of {@code POST /api/sync/run} — a manual, on-demand sync trigger.
 *
 * <p>All fields are optional. Whatever you leave out falls back to the
 * nightly job's configured values, so you can run a tiny targeted batch or
 * a full default batch.
 *
 * <pre>
 * {
 *   "mode":     "forward",   // forward | backfill | both  (default forward)
 *   "count":    50,          // items to process this run (default = SYNC_BATCH_SIZE)
 *   "from":     159000,      // forward: start private_no (overrides cursor)
 *                          //   backfill: start AFTER this private_no
 *   "to":       159049,      // forward: end private_no -> scans [from, to]
 *   "delayMs":  0            // pause between lookups (default = SYNC_DELAY_MS)
 * }
 * </pre>
 *
 * <p>Manual runs do **not** change the nightly cursor, so the scheduled job
 * keeps scanning normally; any duplicate lookups are harmless (upserts are
 * idempotent).
 */
public record SyncRunRequest(
        String mode,
        Integer count,
        Integer from,
        Integer to,
        Integer delayMs
) {
}
