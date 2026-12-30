# Milestone 02 — Backend skeleton (cross-cutting foundations)

Status: **FROZEN** (2026-12-30) · **DONE** (2026-12-30)
Branch: `milestone/02-backend-skeleton`
Tag: `v0.2.0`

## Goal

Give every future feature the same backend shape — configuration profiles, one error
contract, request tracing, logging, formatting and test patterns — before the first real
feature (M4 auth) is written.

## In scope

- Spotless (`google-java-format`) with `check` bound to `verify`; existing sources reformatted.
- Profiles: shared `application.yml` + `local` (default), `test`, `prod`.
- `common/error`: `ErrorCode`, `ApiError`, `FieldViolation`, `ApiException` +
  `NotFoundException`, `ConflictException`, `BadRequestException`, `GlobalExceptionHandler`.
- `common/web`: `RequestId`, `RequestIdFilter` — id in MDC, response header, access log.
- Tests: error contract (400 validation, 400 malformed body, 404 exception, 404 route,
  409, 500 safe message), request-id behaviour, request-id unit rules, health regression.
- Docs: error contract, backend conventions, ADR-0005, glossary, learning notes.

## Out of scope

- Business endpoints, JPA entities, Flyway migrations (M3–M5).
- Security, 401/403 error codes (M4).
- JSON log format, metrics, tracing spans (M12).
- Frontend changes.

## Concepts to learn

1. What a **cross-cutting concern** is (error handling, logging, config apply to every feature).
2. `@RestControllerAdvice` and why exceptions are data, not HTTP.
3. Filters (`OncePerRequestFilter`) and SLF4J **MDC** — a correlation id for one request.
4. **12-factor configuration**: profiles, env vars, fail-fast in production.
5. Test slices (`@WebMvcTest`) and a **test-only controller**.
6. Why an automatic formatter is part of the build, not a personal preference.

## Acceptance checklist

- [x] `./mvnw spring-boot:run` works with no environment variables (default `local` profile).
- [x] `prod` profile refuses to start without `DB_URL` / `DB_USER` / `DB_PASSWORD`.
- [x] Every tested error matches `docs/api/error-contract.md` (400/404/409/500).
- [x] A 500 response contains only `Internal server error` — no class name, no message.
- [x] `X-Request-Id` is echoed when valid, regenerated when unsafe/missing, and matches the error body.
- [x] Access log line contains method, path, status, duration, request id.
- [x] `/api/health` response is unchanged; all pre-M2 tests still pass.
- [x] `./mvnw verify` runs Spotless check + tests; CI green.
- [x] Docs, ADR-0005 and learning notes written; merged to `main`; tagged `v0.2.0`.

## Testing activity

Recorded 2026-12-30. M2 changes backend plumbing only; the frontend was untouched, so the
frontend→backend check is a regression check of the existing health page.

### Automated (run locally by the assistant)

| Layer | What it proves | Command | Result |
|---|---|---|---|
| Backend unit | `DatabaseHealthServiceTest` (2) — UP/DOWN mapping | `./mvnw test` | pass |
| Backend web slice | `HealthControllerTest` (3) — health JSON + `X-Request-Id` echo | `./mvnw test` | pass |
| Backend unit | `RequestIdFilterTest` (5) — safe id kept; short/unsafe/missing replaced by UUID | `./mvnw test` | pass |
| Backend web slice | `GlobalExceptionHandlerTest` (10) — 400 validation + `fieldErrors`, 400 malformed JSON, 404 exception + unknown route, 409 conflict, 500 generic message, request-id header/body match, unsafe/missing id replacement | `./mvnw test` | pass |
| Backend context | `CodeEvalXApplicationTests` (1) — context starts with `test` profile | `./mvnw test` | pass |
| Build gate | total 21 tests + Spotless format check | `./mvnw verify` | BUILD SUCCESS |

### Live checks against the built jar (`target/codeevalx-api-0.2.0.jar`, port 18080)

| Layer | What was tested | How | Observed result |
|---|---|---|---|
| Backend → DB | Health query reaches PostgreSQL and reports both statuses | `curl -si localhost:18080/api/health` | `200`, `{"api":"UP","database":"UP","version":"0.2.0"}`, `X-Request-Id` header present |
| Client → backend | Unknown route uses the frozen error envelope | `curl -si localhost:18080/api/nope` | `404`, `code=NOT_FOUND`, message `No endpoint GET /api/nope`, body `requestId` = header `X-Request-Id` |
| Client → backend | Safe client-supplied id is echoed | `curl -si -H 'X-Request-Id: my-test-123456' .../api/nope` | same id in response header and error body |
| Client → backend | Unsafe id is rejected and replaced | `curl -si -H 'X-Request-Id: bad id!' .../api/nope` | response id is a generated UUID, not `bad id!` |
| Logging | Access log line has request id, method, path, status, duration | grep server log for `RequestIdFilter` | `INFO [req=my-test-123456] ... GET /api/nope -> 404 (1 ms)` |
| Config | `prod` profile fails fast without DB env vars | `SPRING_PROFILES_ACTIVE=prod` and no `DB_URL` → run jar | exit code 1 at startup: `'url' must start with "jdbc"` |
| Formatting | Unformatted Java fails the build gate | `./mvnw verify` runs `spotless:check` | Spotless check executed before tests, BUILD SUCCESS on formatted tree |

### Reviewer manual test plan

Prerequisites: `docker compose up -d db` (healthy), port `8080` free.

1. **Default profile with no env vars (backend → DB)**
   ```bash
   cd backend && ./mvnw spring-boot:run
   ```
   Expected: app starts with the `local` profile (no env vars needed).
   In a second terminal:
   ```bash
   curl -i localhost:8080/api/health
   ```
   Expected: `200`, `{"api":"UP","database":"UP","version":"0.2.0"}`, and an `X-Request-Id` response header.

2. **Database down / up (backend → DB)**
   ```bash
   docker compose stop db
   curl -s localhost:8080/api/health
   docker compose start db
   ```
   Expected: while DB is stopped, API still answers `200` with `"api":"UP","database":"DOWN"` and does not crash; after restart, returns `"database":"UP"` again (allow a few seconds).

3. **Unknown route envelope + request id in logs (client → backend)**
   ```bash
   curl -i localhost:8080/api/nope
   ```
   Expected: `404` with `{"timestamp":...,"status":404,"code":"NOT_FOUND","message":"No endpoint GET /api/nope","path":"/api/nope","requestId":"<uuid>"}` and matching `X-Request-Id` header. Copy the `requestId` and verify a line like `INFO [req=<same id>] ... RequestIdFilter : GET /api/nope -> 404 (... ms)` appears in the API console.

4. **Client-supplied request id**
   ```bash
   curl -i -H 'X-Request-Id: my-test-123456' localhost:8080/api/nope
   curl -i -H 'X-Request-Id: x' localhost:8080/api/nope
   ```
   Expected: first echoes `my-test-123456` in header and body; second returns a UUID instead of `x`.

5. **Prod profile fail-fast (config)**
   Stop the dev server (`Ctrl+C`), then:
   ```bash
   env -u DB_URL -u DB_USER -u DB_PASSWORD SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
   ```
   Expected: startup fails with a clear datasource error (`'url' must start with "jdbc"`). Then with explicit env vars:
   ```bash
   DB_URL=jdbc:postgresql://localhost:5432/codeevalx DB_USER=codeevalx DB_PASSWORD=codeevalx \
     SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
   ```
   Expected: starts with `INFO` logs; `curl -s localhost:8080/actuator/health` returns `{"status":"UP"}` without component details.

6. **Frontend → backend regression (no UI changed in M2)**
   Start API (`./mvnw spring-boot:run`) and `cd frontend && npm run dev`, open `http://localhost:5173`.
   Expected: API ✅ and DB ✅ both green (health payload still matches what the React panel parses).

7. **Formatter gate**
   Change indentation in any Java file, run `./mvnw verify`.
   Expected: Spotless check fails. Run `./mvnw spotless:apply`, then `./mvnw verify` passes; `git diff` should show only formatting changes — revert them.

8. **Full automated run**: `cd backend && ./mvnw verify` → 21 tests, 0 failures, BUILD SUCCESS.

### Gaps / not testable live in M2

- 400 validation, 409 conflict and 500 safe-message cannot be triggered through production endpoints yet (none throw them); they are covered by `GlobalExceptionHandlerTest` using a test-only controller.
- No auth/401/403 yet — added in M4.
- Browser rendering of error states is not implemented until the frontend consumes these errors (later milestone).

## API changes

No new endpoints. All error responses now follow the frozen contract in
`docs/api/error-contract.md`; every response carries `X-Request-Id`.

## Schema changes

None.

## Diagrams updated

- `docs/architecture/backend-conventions.md` (new) — package layout and request lifecycle.
- `docs/architecture/README.md` — index updated.
- `context.md`, `containers.md`, `er.md`, `verdict-state-machine.md` — unchanged.

## Decisions recorded

- ADR-0005 — backend cross-cutting conventions.

## Recap

### What I built

The cross-cutting skeleton: profiles, error envelope + handler, request-id filter with
access logging, formatter, and contract tests using a test-only controller.

### What I learned

- A `@WebMvcTest` slice only includes the controllers you point it at; a nested test
  controller must be imported explicitly, otherwise every route is a 404.
- A `@RestControllerAdvice` also catches framework exceptions (`NoResourceFoundException`)
  so even an unknown route returns the team's envelope.
- A filter that puts an id in the MDC must remove it in `finally` — pooled threads would
  otherwise leak one request's id into the next.
- `NON_EMPTY` on a record removes `fieldErrors` from every error that is not validation.

### What I would do differently

- Nothing structural. Adding `@RequestId` filter order and the log pattern could have been
  written together with the first real endpoint; doing it now avoids retrofitting.

### Evidence (verified locally)

```
./mvnw verify         → 21 tests, 0 failures, spotless check passed
GET /api/health       → unchanged payload + X-Request-Id header
GET /api/nope         → 404 {"status":404,"code":"NOT_FOUND",...}
prod profile, no env  → startup fails (exit 1): DataSource cannot be created because
                        'url' must start with "jdbc" (DB_URL was never resolved)
```
