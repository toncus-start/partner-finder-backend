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
import java.util.Map;
import java.util.Optional;

/**
 * Nightly OpenTalk sync (Plan A).
 *
 * <p>Scans a window of sequential private numbers starting just past the
 * last synced number (or just past the newest row on a first run), looks
 * each up, fetches the profile, and upserts it into {@code partners}.
 *
 * <p>Robustness:
 * <ul>
 *   <li>The cursor lives in {@code sync_state} and is advanced after every
 *       number, so a crash mid-run resumes cleanly next night.</li>
 *   <li>A run stops early once {@code stop-after-misses} consecutive numbers
 *       come back "no user found" — the frontier has caught up.</li>
 *   <li>A transient/auth error stops the run <em>without</em> advancing past
 *       the failing number, so it is retried next night.</li>
 *   <li>Rename detection (Plan B): the old display name is recorded as an
 *       alias and {@code search_names} is refreshed, so old-name searches
 *       keep working.</li>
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
            syncOnce();
        } catch (Exception e) {
            log.error("OpenTalk sync failed unexpectedly", e);
            markError(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    private void syncOnce() {
        SyncState state = syncStateRepository.load();
        long cursor = state.getLastSyncedPrivateNo();

        long start;
        if (cursor > 0) {
            start = cursor + 1;
        } else {
            long auto = partnerRepository.maxPrivateNo() + 1L;
            start = Math.max(startFrom, auto);
        }
        long end = start + batchSize - 1;

        log.info("OpenTalk sync starting: scan [{}, {}] (batch {}), previous cursor {}",
                start, end, batchSize, cursor);

        int syncedThisRun = 0;
        int consecutiveMisses = 0;
        String runStatus = "ok";

        for (long n = start; n <= end; n++) {
            int num = (int) n;
            try {
                Optional<LookupUser> found = openTalkClient.lookupUser(num);
                if (found.isPresent()) {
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
                log.warn("OpenTalk sync stopped at {}: {}", num, e.getMessage());
                runStatus = "error";
                break;
            }

            if (consecutiveMisses >= stopAfterMisses) {
                log.info("OpenTalk sync early-stopped: {} consecutive misses — frontier caught up",
                        consecutiveMisses);
                runStatus = "stopped";
                break;
            }

            sleep(delayMs);
        }

        if (!"error".equals(state.getStatus())) {
            state.setStatus(runStatus);
            state.setLastError(null); // clear a stale error from a previous failed run
        }
        state.setRowsSyncedTotal(state.getRowsSyncedTotal() + syncedThisRun);
        state.setLastSyncAt(LocalDateTime.now());
        syncStateRepository.save(state);

        log.info("OpenTalk sync finished: status={}, cursor now {}, synced {} this run, total {}",
                state.getStatus(), state.getLastSyncedPrivateNo(),
                syncedThisRun, state.getRowsSyncedTotal());
    }

    /** Build a Partner from a lookup + profile. age/interests stay null (OpenTalk has none). */
    private Partner toPartner(int privateNo, LookupUser u, Map<String, Object> profile) {
        String name = firstNonBlank(str(profile.get("display_name")), u.displayName());
        if (name == null || name.isBlank()) {
            name = "Unknown"; // partners.name is NOT NULL
        }
        String uid = firstNonBlank(str(profile.get("uid")), u.uid());
        return new Partner(
                privateNo,
                name,
                str(profile.get("gender")),
                uid,
                str(profile.get("email")),
                str(profile.get("country")),
                str(profile.get("state")),
                str(profile.get("android_id")),
                parseBilling(str(profile.get("nextBillingDate"))));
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
