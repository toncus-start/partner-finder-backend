-- ============================================================
-- schema.sql - creates the partners + search_history tables
-- Idempotent (IF NOT EXISTS) so it is safe to run on every startup.
-- ============================================================

-- ------------------------------------------------------------
-- partners: one row per private number.
-- private_no == queried_number  (same value)
-- name       == display_name    (same value)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS partners (
                                        private_no        INTEGER      PRIMARY KEY,
                                        name              VARCHAR(100) NOT NULL,
    gender            VARCHAR(10)  NOT NULL
    CHECK (LOWER(gender) IN ('male', 'female', 'unknown')),
    uid               VARCHAR(100),
    email             VARCHAR(255),
    country           VARCHAR(100),
    state             VARCHAR(150),
    android_id        VARCHAR(100),
    next_billing_date TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_partners_uid   ON partners (uid);
CREATE INDEX IF NOT EXISTS idx_partners_email ON partners (email);

-- ------------------------------------------------------------
-- Advanced-search columns (added by the "advanced-search-filters" feature).
--   age:       powers the minAge / maxAge range filter (nullable, sane bounds).
--   interests: comma-separated tags matched case-insensitively by the
--              /api/partners/search?interests=... filter.
-- ALTER ... ADD COLUMN IF NOT EXISTS keeps this idempotent across every
-- startup (Spring runs schema.sql on each boot in both dev and prod).
-- ------------------------------------------------------------
ALTER TABLE partners ADD COLUMN IF NOT EXISTS age       INTEGER CHECK (age IS NULL OR (age >= 0 AND age <= 150));
ALTER TABLE partners ADD COLUMN IF NOT EXISTS interests VARCHAR(500);

CREATE INDEX IF NOT EXISTS idx_partners_age     ON partners (age);
CREATE INDEX IF NOT EXISTS idx_partners_country ON partners (country);
CREATE INDEX IF NOT EXISTS idx_partners_state   ON partners (state);

-- ------------------------------------------------------------
-- search_history: one row per (user, query, mode)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS search_history (
                                              id           BIGSERIAL    PRIMARY KEY,
                                              username     VARCHAR(100) NOT NULL,
    query        VARCHAR(255) NOT NULL,
    search_mode  VARCHAR(30)  NOT NULL DEFAULT 'PATTERN',
    result_count INTEGER      NOT NULL DEFAULT 0,
    searched_at  TIMESTAMP    NOT NULL DEFAULT NOW()
    );

CREATE INDEX IF NOT EXISTS idx_search_history_user
    ON search_history (username, searched_at DESC);

CREATE TABLE IF NOT EXISTS favourites (
                                          id         BIGSERIAL    PRIMARY KEY,
                                          username   VARCHAR(100) NOT NULL,
    private_no INTEGER      NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_favourites_user_partner UNIQUE (username, private_no)
    );

CREATE INDEX IF NOT EXISTS idx_favourites_user
    ON favourites (username, created_at DESC);

-- -----------------------------------------------------------
-- auth_token: persistent bearer tokens for the API.
--   The previous TokenStore kept tokens only in memory, so every time the
--   Render free-tier instance restarted (sleep -> wake -> new JVM) all
--   sessions were lost and users were forced to log in again on every app
--   open. Storing tokens here makes sessions survive restarts.
--   Tokens are random UUIDs; expires_at enforces the validity window.
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS auth_token (
    token      VARCHAR(100) PRIMARY KEY,
    username   VARCHAR(100) NOT NULL,
    issued_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP    NOT NULL
    );

CREATE INDEX IF NOT EXISTS idx_auth_token_expires
    ON auth_token (expires_at);

-- -----------------------------------------------------------
-- Nightly OpenTalk sync (Plan A/B).
--
-- aliases: previous display names for a partner, kept so a rename
--   (e.g. "Akash" -> "Suraj") still matches old searches. Populated
--   ONLY from names OpenTalk actually returned — never guessed — so it
--   is leak-proof. Unique (private_no, alias) makes repeated renames of
--   the same name a no-op.
-- sync_state: singleton row (id = 1) holding the nightly scan cursor.
--   Storing the cursor in the DB makes the job crash-safe: if the
--   process dies mid-run, the next run resumes from the last fully
--   processed number.
-- search_names: denormalized comma-joined index of the current name +
--   all aliases, kept in sync by the job so name searches can also
--   match old names without a join.
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS aliases (
    id          BIGSERIAL    PRIMARY KEY,
    private_no  INTEGER      NOT NULL REFERENCES partners(private_no),
    alias       VARCHAR(250) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_aliases_partner_alias UNIQUE (private_no, alias)
    );

CREATE INDEX IF NOT EXISTS idx_aliases_private_no
    ON aliases (private_no);

CREATE TABLE IF NOT EXISTS sync_state (
    id                      SERIAL      PRIMARY KEY,
    last_synced_private_no  INTEGER     NOT NULL DEFAULT 0,
    last_sync_at            TIMESTAMP,
    last_error              TEXT,
    rows_synced_total       INTEGER     NOT NULL DEFAULT 0,
    status                  VARCHAR(30) NOT NULL DEFAULT 'idle',
    backfill_cursor         INTEGER     NOT NULL DEFAULT 0,
    backfill_done           BOOLEAN     NOT NULL DEFAULT false
    );

-- Seed the singleton row once (idempotent).
INSERT INTO sync_state (id, status) VALUES (1, 'idle')
    ON CONFLICT (id) DO NOTHING;

-- Idempotent ALTERs so existing databases pick up the new columns too
-- (the CREATE TABLE above only applies to brand-new databases).
ALTER TABLE sync_state ADD COLUMN IF NOT EXISTS backfill_cursor INTEGER NOT NULL DEFAULT 0;
ALTER TABLE sync_state ADD COLUMN IF NOT EXISTS backfill_done   BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE partners ADD COLUMN IF NOT EXISTS search_names TEXT;

CREATE INDEX IF NOT EXISTS idx_partners_search_names
    ON partners (search_names);

-- photo_url: the user's avatar, returned by OpenTalk's profile endpoint
-- (/sendGetOtherUserProfile). Stored as a URL string; the frontend loads
-- the image directly from it. Nullable (some users have no photo).
ALTER TABLE partners ADD COLUMN IF NOT EXISTS photo_url VARCHAR(1000);