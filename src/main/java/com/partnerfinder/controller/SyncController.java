package com.partnerfinder.controller;

import com.partnerfinder.dto.SyncRunRequest;
import com.partnerfinder.dto.SyncRunResponse;
import com.partnerfinder.sync.SyncJob;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Manual, on-demand sync trigger.
 *
 * <pre>
 * POST /api/sync/run
 * Authorization: Basic ...   (admin / 123456)   or   Bearer &lt;token&gt;
 *
 * Body (all fields optional):
 * {
 *   "mode":     "forward",   // forward | backfill | both
 *   "count":    50,          // items to process (default = SYNC_BATCH_SIZE)
 *   "from":     159000,      // forward: start; backfill: start after
 *   "to":       159049,      // forward: end -> scans [from, to]
 *   "delayMs":  0            // pause between lookups (default = SYNC_DELAY_MS)
 * }
 * </pre>
 *
 * <p>Requires authentication (same as every other /api endpoint). Manual runs
 * do not change the nightly cursor.
 */
@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncJob syncJob;

    public SyncController(SyncJob syncJob) {
        this.syncJob = syncJob;
    }

    @PostMapping("/run")
    public ResponseEntity<SyncRunResponse> run(@RequestBody(required = false) SyncRunRequest request) {
        try {
            return ResponseEntity.ok(syncJob.runManual(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(new SyncRunResponse(null, "error", "", 0, 0, 0, 0, 0, e.getMessage()));
        }
    }
}
