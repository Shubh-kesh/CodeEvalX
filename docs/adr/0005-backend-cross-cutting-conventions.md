# ADR-0005 — Backend cross-cutting conventions

- **Status:** Accepted
- **Date:** 2026-12-30
- **Milestone:** M2

## Context

Until now the backend has one endpoint and no shared rules. The first real feature (auth,
M4) is about to arrive, followed by five more. If each feature invents its own error shape,
logging format and configuration style, the frontend must special-case every failure and
debugging becomes guesswork. M2 settles these conventions once, before there is anything
to retrofit.

## Decision

1. **Error envelope.** All errors are `ApiError`: `timestamp, status, code, message, path,
   requestId` plus `fieldErrors` when validation failed. `code` is a stable enum name
   (`VALIDATION_FAILED`, `NOT_FOUND`, …).
2. **Exceptions, not responses.** Services throw `ApiException` subclasses
   (`NotFoundException`, `ConflictException`, `BadRequestException`). One
   `@RestControllerAdvice` maps every exception — including framework ones — to the envelope.
3. **500 never leaks.** Unexpected exceptions return `Internal server error`; the stack
   trace is logged with the request id.
4. **Request ids.** A `OncePerRequestFilter` accepts a client `X-Request-Id` only if it
   matches `[A-Za-z0-9_-]{8,64}`, otherwise generates a UUID. It writes the id to MDC, the
   response header, and echoes it in error bodies.
5. **Logs stay readable.** Plain text log pattern with the request id; one access-log line
   per request (method, path, status, duration).
6. **Profiles.** `application.yml` is shared; `local` (default), `test` and `prod` hold the
   differences. `prod` has no defaults for DB settings and fails fast if they are missing.
7. **Formatting.** Spotless with Google Java Format, checked in `verify` so CI enforces it.
8. **Test-only controllers.** Error contract tests use a controller that exists only in
   test sources; no demo endpoints pollute production code.

## Rationale

- A single envelope lets the frontend write **one** error handler for the whole app.
- Stable string codes are easier to read and log than numbers and are language-agnostic.
- Correlating client-visible errors with server logs via a request id is the cheapest
  observability win possible, and it is a habit worth learning before metrics/tracing.
- Profiles separate "where am I running" from "what the app does"; required env vars in prod
  prevent silent fallback to localhost credentials.
- Spotless removes style from code review entirely.

## Consequences

- Every feature must use `ApiException` subclasses or its failures will look different.
- Adding an error code means editing `ErrorCode` (one file) plus a test.
- Controllers that want custom error messages must pass them through exception messages.
- `X-Request-Id` is returned on every response, including successful ones.
- The test profile needs a placeholder datasource URL even though tests never connect.

## Alternatives rejected

- Returning Spring's default `ProblemDetail` — less control over `requestId`/`code`, and
  inconsistent with the envelope frozen in `endpoints.md`.
- Numeric error codes — opaque in logs and harder to teach.
- JSON logs now — production-realistic but unreadable in a classroom terminal; can be added
  in M12 via the profile.
- Exposing exception messages on 500 — leaks internals and teaches a habit that must later
  be unlearned.
- No request-id filter until "later" — retrofitting correlation ids into every log line is
  far harder than starting with it.
