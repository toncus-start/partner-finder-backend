# Partner Finder Backend

Spring Boot 3 (Java 17) REST API for searching partners stored in a Neon PostgreSQL database.

## Endpoints

- `POST /api/auth/login` — public, returns a bearer token (user: `admin` / `admin123`)
- `POST /api/auth/logout` — revokes the token
- `GET /api/partners/search` — authenticated, supports advanced filters (below)
- `GET /api/partners/countries` — distinct countries (facet)
- `GET /api/partners/states?country=<c>` — distinct states for a country (facet)
- `GET /api/partners/ages` — distinct ages (facet, for the age-range picker)
- `GET /api/partners/interests` — distinct interest tags (facet)
- `GET /actuator/health` — public health check

## Advanced search filters

`GET /api/partners/search` accepts all of the following, all optional. With no
filters at all it returns the full directory paginated.

| Param      | Meaning |
|------------|---------|
| `name`     | Text query. Matching is controlled by `mode` + `searchBy`. |
| `mode`     | `PATTERN` (default), `PREFIX`, `EXACT`, `EXACT_IGNORE_CASE` |
| `searchBy` | `NAME` (default), `EMAIL`, `PRIVATE_NO` |
| `gender`   | `MALE`, `FEMALE`, `UNKNOWN` |
| `country`  | Exact country match |
| `state`    | Exact state match |
| `minAge`   | Inclusive lower bound on age |
| `maxAge`   | Inclusive upper bound on age |
| `interests`| Comma-separated keywords. A partner matches if it has **any** of them (case-insensitive substring match). |
| `page`     | Zero-based page index (default `0`) |
| `size`     | Page size, capped at `100` (default `20`) |

Filters combine with AND. The `interests` list is a single OR-group, so it
composites correctly with the other AND-ed filters.

### Examples

```
# Name contains "ani"
curl "http://localhost:8080/api/partners/search?name=ani"

# Female, 25–40, with "music" or "travel" interest
curl "http://localhost:8080/api/partners/search?gender=FEMALE&minAge=25&maxAge=40&interests=music,travel"

# Multiple interests (OR): music OR gaming
curl "http://localhost:8080/api/partners/search?interests=music,gaming"

# Exact email match
curl "http://localhost:8080/api/partners/search?searchBy=EMAIL&mode=EXACT&name=user@example.com"
```

### Facet endpoints

Return distinct, sorted values present in the `partners` table so a UI can build
its filter controls:

- `GET /api/partners/countries` → `["India", "United States", ...]`
- `GET /api/partners/states?country=India` → `["Maharashtra", "Tamil Nadu", ...]`
- `GET /api/partners/ages` → `[19, 20, 22, ...]`
- `GET /api/partners/interests` → `["art", "cooking", "fitness", ...]`

Each facet endpoint requires authentication (bearer token or HTTP Basic).

## Schema

`src/main/resources/schema.sql` runs on every startup (`spring.sql.init.mode=always`
in both `dev` and `prod`) and is idempotent. The `age` and `interests` columns are
added via `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`, so an existing database is
upgraded automatically on the next boot with no manual migration step.

## Run locally

1. Copy your Neon connection details into `.env` (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
2. `mvn spring-boot:run`  (or run `PartnerFinderApplication` from IntelliJ)
3. Test:
   ```
   curl.exe -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
   curl.exe "http://localhost:8080/api/partners/search?name=ani" -H "Authorization: Bearer <TOKEN>"
   ```

## Docker

```
docker build -t partner-finder-backend .
docker run --rm -p 8080:8080 --env-file .env partner-finder-backend
```

## Deploy on Render

Create a **Web Service** from the GitHub repo (Runtime: Docker) and set the environment
variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SPRING_PROFILES_ACTIVE=prod`.
The `prod` profile runs `schema.sql` on startup, which applies the `age` / `interests`
columns to your existing Neon database automatically.

## Keep the service awake (free, reliable)

Render free web services **sleep after ~15 minutes of no inbound traffic**, and the
next request then pays a **~50s cold-start** penalty. A sleeping JVM also cannot fire
`@Scheduled` tasks, so the nightly sync would not run either.

A sleeping Render service can only be kept awake by an **inbound HTTP request from
outside the app**. The most reliable, zero-cost way is an **external free uptime
monitor** — it does not depend on Render's own cron infrastructure (which proved
unreliable: a `render.yaml` Cron Job did not deliver pings and the service still spun
down at the 15-min timeout).

### Primary method — external uptime monitor (recommended)

Use **UptimeRobot free** (https://uptimerobot.com — free tier, $0) to ping the
`/api/health` endpoint every 5 minutes:

1. Sign up for a free UptimeRobot account.
2. Add a new monitor:
   - **Type:** HTTP(s)
   - **URL:** `https://partner-finder-backend-latest.onrender.com/api/health`
   - **Interval:** 5 minutes (free tier allows this)
   - **Timeout:** 120 seconds (covers the ~50s wake latency when the service is asleep)
3. Save it. UptimeRobot will hit the URL every 5 minutes.

**Ping `/api/health`, NOT `/actuator/health`.** The Actuator health endpoint
includes a `db` (DataSource) health indicator and returns **HTTP 503 (DOWN)** whenever
the DB check fails — even if the service is up and serving requests. A 503 makes
UptimeRobot report the monitor as **Down** and can let the service sleep, defeating the
keep-alive. `/api/health` is a dedicated, **DB-free** endpoint that always returns
**HTTP 200** as long as the process is up, so a DB blip can never cause a false "Down".

Each ping is an inbound request that **resets Render's 15-min idle timer** (and wakes
the service if it had already slept), so the service stays continuously awake — no
50s delay on user requests. This costs **$0** and consumes **zero Render instance
hours**, so it leaves the full 750 h/month budget for the web service itself.

> The same pings also wake the service around 00:00 IST, so the nightly
> `@Scheduled` sync fires on a warm instance.

### Backup method — Render Cron Job (`render.yaml`)

A `render.yaml` Cron Job that pings `/api/health` every 10 minutes is included
as a backup. **Note:** in practice Render did not reliably create/run this Cron Job
from the blueprint, so it did not keep the service awake on its own. If you use it,
verify the job exists in **Render → your project → Cron Jobs** after deploying. Prefer
the external monitor above as the primary keep-alive.

### Instance-hour budget

Keeping the web service awake 24/7 consumes **~720–744 h/month** — the bulk of the
**750 free instance-hour** limit. The external monitor adds **zero** Render hours.
Monitor **Free Instance Hours** in the Render dashboard; if usage approaches 750 h,
the service will need to sleep during off-hours (e.g. restrict keep-alive pings to your
active hours) to stay within the free limit.

