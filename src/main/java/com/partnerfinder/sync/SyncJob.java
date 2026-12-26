package com.partnerfinder.sync;

import com.partnerfinder.client.LookupUser;
import com.partnerfinder.client.OpenTalkClient;
import com.partnerfinder.client.OpenTalkException;
import com.partnerfinder.entity.Partner;
import com.partnerfinder.repository.PartnerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Nightly OpenTalk sync (Plan A) + photo backfill.
 *
 * <p>Two modes, dispatched each run:
 * <ul>
 *   <li><b>Backfill</b> (when {@code SYNC_BACKFILL=true} and not yet done):
 *       walks the existing {@code partners} rows in batches and re-fetches each
 *       user (lookup -> profile -> upsert) to populate fields that were missing
 *       at the time they were first inserted — notably {@code photo_url}. Uses
 *       the exact same per-number logic as the forward scan. Stops when every
 *       existing row has been refreshed, then flips {@code backfill_done}.</li>
 *   <li><b>Forward scan</b> (default, or after backfill is done): scans a
 *       window of sequential private numbers just past the last synced number
 *       (or just past the newest row on a first run), looking up new users.</li>
 * </ul>
 *
 * <p>Robustness (both modes):
 * <ul>
 *   <li>Cursors live in {@code sync_state} and are advanced after every
 *       number, so a crash mid-run resumes cleanly next night.</li>
 *   <li>The forward scan stops early once {@code stop-after-misses}
 *       consecutive numbers come back "no user found" — the frontier has
 *       caught up.</li>
 *   <li>A transient/auth error stops the run <em>without</em> advancing past
 *       the failing number, so it is retried next night.</li>
 *   <li>Rename detection: the old display name is recorded as an alias and
 *       {@code search_names} is refreshed.</li>
 * </ul>
 */
@Component
public class SyncJob {

    private static final Logger log = LoggerFactory.getLogger(SyncJob.class);

    @Value("${app.sync.enabled:false}")
    private boolean enabled;

    @Value("${app.sync.batch-size:1000}")
    private int batchSize;

    @Value("${app.sync.stop-after-misses:20}")
    private int stopAfterMisses;

    @Value("${app.sync.delay-ms:100}")
    private long delayMs;

    @Value("${app.sync.start-from:0}")
    private long startFrom;

    @Value("${app.sync.backfill:false}")
    private boolean backfillEnabled;

    private final OpenTalkClient openTalkClient;
    private final PartnerRepository partnerRepository;
    private final SyncStateRepository syncStateRepository;

    public SyncJob(OpenTalkClient openTalkClient,
                   PartnerRepository partnerRepository,
                   SyncStateRepository syncStateRepository) {
        this.openTalkClient = openTalkClient;
        this.partnerRepository = partnerRepository;
        this.syncStateRepository = syncStateRepository;
    }

    @Scheduled(cron = "${app.sync.cron:0 0 0 * * ?}")
    public void runNightlySync() {
        if (!enabled) {
            log.debug("OpenTalk sync disabled (SYNC_ENABLED=false) — skipping");
            return;
        }
        if (!openTalkClient.hasGoogleIdToken()) {
            log.error("OpenTalk sync is enabled but OPENTALK_GOOGLE_ID_TOKEN is not configured — skipping");
            markError("OPENTALK_GOOGLE_ID_TOKEN not configured");
            return;
        }

        try {
            SyncState state = syncStateRepository.load();
            if (backfillEnabled && !state.isBackfillDone()) {
                runBackfill(state);
            } else {
                runForwardScan(state);
            }
        } catch (Exception e) {
            log.error("OpenTalk sync failed unexpectedly", e);
            markError(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Forward scan (new users)
    // ------------------------------------------------------------------

    private void runForwardScan(SyncState state) {
        long cursor = state.getLastSyncedPrivateNo();

        long start;
        if (cursor > 0) {
            start = cursor + 1;
        } else {
            long auto = partnerRepository.maxPrivateNo() + 1L;
            start = Math.max(startFrom, auto);
        }
        long end = start + batchSize - 1;

        log.info("OpenTalk forward sync starting: scan [{}, {}] (batch {}), previous cursor {}",
                start, end, batchSize, cursor);

        int syncedThisRun = 0;
        int consecutiveMisses = 0;
        String runStatus = "ok";

        for (long n = start; n <= end; n++) {
            int num = (int) n;
            try {
                boolean found = processNumber(num);
                if (found) {
                    syncedThisRun++;
                    consecutiveMisses = 0;
                } else {
                    consecutiveMisses++;
                }

                // This number is definitively processed — advance the cursor so a
                // crash later resumes here.
                state.setLastSyncedPrivateNo(num);
                syncStateRepository.save(state);
            } catch (OpenTalkException e) {
                // Transient/auth-dead: stop without advancing past this number.
                state.setLastError(e.getMessage());
                state.setStatus("error");
                state.setLastSyncAt(LocalDateTime.now());
                syncStateRepository.save(state);
                log.warn("OpenTalk forward sync stopped at {}: {}", num, e.getMessage());
                runStatus = "error";
                break;
            }

            if (consecutiveMisses >= stopAfterMisses) {
                log.info("OpenTalk forward sync early-stopped: {} consecutive misses — frontier caught up",
                        consecutiveMisses);
                runStatus = "stopped";
                break;
            }

            sleep(delayMs);
        }

        finishRun(state, runStatus, syncedThisRun, "Forward");
    }

    // ------------------------------------------------------------------
    // Backfill (refresh existing rows — e.g. to capture photo_url)
    // ------------------------------------------------------------------

    private void runBackfill(SyncState state) {
        if (state.isBackfillDone()) {
            log.info("Backfill already complete — skipping");
            return;
        }

        List<Integer> batch = partnerRepository.findPrivateNosForBackfill(state.getBackfillCursor(), batchSize);
        if (batch.isEmpty()) {
            state.setBackfillDone(true);
            state.setBackfillCursor(0);
            syncStateRepository.save(state);
            log.info("Backfill complete — no more existing users to refresh");
            return;
        }

        log.info("Backfill: refreshing {} existing users (cursor was {}, done={})",
                batch.size(), state.getBackfillCursor(), state.isBackfillDone());

        int syncedThisRun = 0;
        String runStatus = "ok";

        for (int num : batch) {
            try {
                if (processNumber(num)) {
                    syncedThisRun++;
                }
                state.setBackfillCursor(num);
                syncStateRepository.save(state);
            } catch (OpenTalkException e) {
                state.setLastError(e.getMessage());
                state.setStatus("error");
                state.setLastSyncAt(LocalDateTime.now());
                syncStateRepository.save(state);
                log.warn("Backfill stopped at {}: {}", num, e.getMessage());
                runStatus = "error";
                break;
            }
            sleep(delayMs);
        }

        finishRun(state, runStatus, syncedThisRun, "Backfill");
    }

    // ------------------------------------------------------------------
    // Shared per-number work
    // ------------------------------------------------------------------

    /**
     * Look up a single private number, fetch its profile, and upsert it into
     * {@code partners} (refreshing photo_url and the other profile fields, and
     * handling renames). Returns true if a user was found and synced, false if
     * OpenTalk definitively reported "no user found".
     *
     * @throws OpenTalkException on auth-dead or exhausted transient errors.
     */
    private boolean processNumber(int num) {
        Optional<LookupUser> found = openTalkClient.lookupUser(num);
        if (found.isEmpty()) {
            return false;
        }
        LookupUser u = found.get();
        Map<String, Object> profile = openTalkClient.getProfile(u.uid());
        Partner p = toPartner(num, u, profile);

        // Rename detection: capture the old name BEFORE the upsert.
        String oldName = partnerRepository.findNameByPrivateNo(num);
        partnerRepository.upsert(p);
        if (oldName != null && !oldName.equalsIgnoreCase(p.getName())) {
            partnerRepository.recordAlias(num, oldName);
            log.info("Rename at {}: '{}' -> '{}' (alias + search_names updated)",
                    num, oldName, p.getName());
        }
        partnerRepository.refreshSearchNames(num);
        return true;
    }

    private void finishRun(SyncState state, String runStatus, int syncedThisRun, String phase) {
        if (!"error".equals(state.getStatus())) {
            state.setStatus(runStatus);
            state.setLastError(null); // clear a stale error from a previous failed run
        }
        state.setRowsSyncedTotal(state.getRowsSyncedTotal() + syncedThisRun);
        state.setLastSyncAt(LocalDateTime.now());
        syncStateRepository.save(state);
        log.info("{} sync finished: status={}, synced {} this run, total {}",
                phase, state.getStatus(), syncedThisRun, state.getRowsSyncedTotal());
    }

    /** Build a Partner from a lookup + profile. age/interests stay null (OpenTalk has none). */
    private Partner toPartner(int privateNo, LookupUser u, Map<String, Object> profile) {
        String name = firstNonBlank(str(profile.get("display_name")), u.displayName());
        if (name == null || name.isBlank()) {
            name = "Unknown"; // partners.name is NOT NULL
        }
        String uid = firstNonBlank(str(profile.get("uid")), u.uid());

        Partner p = new Partner(
                privateNo,
                name,
                str(profile.get("gender")),
                uid,
                str(profile.get("email")),
                str(profile.get("country")),
                str(profile.get("state")),
                str(profile.get("android_id")),
                parseBilling(str(profile.get("nextBillingDate"))));
        // photo_url comes straight from the profile response (no extra API call).
        p.setPhotoUrl(str(profile.get("photo_url")));
        return p;
    }

    private void markError(String message) {
        try {
            SyncState s = syncStateRepository.load();
            s.setLastError(message);
            s.setStatus("error");
            s.setLastSyncAt(LocalDateTime.now());
            syncStateRepository.save(s);
        } catch (Exception e) {
            log.warn("Could not persist sync error state: {}", e.getMessage());
        }
    }

    private static LocalDateTime parseBilling(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException e1) {
            try {
                return LocalDate.parse(s).atStartOfDay();
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        if (b != null && !b.isBlank()) {
            return b;
        }
        return null;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
