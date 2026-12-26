# Partner Finder Backend

Spring Boot 3 (Java 17) REST API for searching partners stored in a Neon PostgreSQL database.

- `POST /api/auth/login` — public, returns a bearer token (user: `admin` / `admin123`)
- `POST /api/auth/logout` — revokes the token
- `GET /api/partners/search?name=<query>` — authenticated, case-insensitive partial match
- `GET /actuator/health` — public health check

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
