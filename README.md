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
