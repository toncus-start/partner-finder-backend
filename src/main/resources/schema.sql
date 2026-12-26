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