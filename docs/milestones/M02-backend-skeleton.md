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
