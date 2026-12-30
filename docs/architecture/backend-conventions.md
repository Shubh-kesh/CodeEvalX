# Backend Conventions

Status: frozen at M2 — 2026-12-30
Companion docs: `docs/api/error-contract.md`, `docs/adr/0005-backend-cross-cutting-conventions.md`.

## 1. Package by feature

```
com.codeevalx
├── CodeEvalXApplication
├── common                 ← cross-cutting code used by every feature
│   ├── error              ErrorCode, ApiError, ApiException (+ subclasses), GlobalExceptionHandler
│   └── web                RequestId, RequestIdFilter
├── health                 feature: liveness + database status (M0)
├── auth                   feature: register/login (M4)
├── problem                feature: problems + test cases (M5)
├── batch                  feature: batches, members, assignments (M5/M6)
├── submission             feature: submit + verdicts (M7/M8)
├── review                 feature: AI review (M10)
└── analytics              feature: faculty dashboards (M11)
```

**Why by feature and not by layer?** Changing "submissions" should touch one folder, not
five (`controller/`, `service/`, `repository/`, `entity/`, `dto/`). Packages that change
together live together.

Inside a feature the layers still exist:

| Layer | Suffix | May depend on | Must never |
|---|---|---|---|
| Web | `*Controller` | its service, DTOs | contain business rules, touch SQL |
| Business | `*Service` | repositories, domain rules | know HTTP status codes, take `HttpServletRequest` |
| Persistence | `*Repository` | database | contain business decisions |
| Data shapes | `*Request`, `*Response`, records | – | leak JPA entities to controllers |

Anything reused by two or more features goes in `common/`. If it is used by only one, it
stays in that feature.

## 2. Request lifecycle

```mermaid
flowchart LR
    C[Client] --> F["RequestIdFilter<br/>id → MDC → header"]
    F --> D[DispatcherServlet]
    D --> CT[Controller]
    CT --> S[Service]
    S --> R[Repository]
    R --> DB[(PostgreSQL)]
    CT -. throws .-> H["GlobalExceptionHandler<br/>@RestControllerAdvice"]
    D -. "no route" .-> H
    H --> E["ApiError JSON<br/>+ X-Request-Id"]
    F --> L["access log<br/>method path status ms"]
```

1. `RequestIdFilter` runs **first** for every request: resolves/creates the id, puts it in
   SLF4J's MDC, sets the response header, starts the timer.
2. The controller translates HTTP to a service call.
3. The service enforces rules and throws `ApiException` subclasses on failure.
4. On success the controller returns a DTO; Jackson serialises it.
5. On failure `GlobalExceptionHandler` builds the single `ApiError` shape.
6. When the response is written, the filter logs one access line and clears the MDC.

## 3. Errors

- Full contract: `docs/api/error-contract.md`.
- **Throw, don't return errors.** Controllers never build error responses.
- Pick the exception by meaning: missing/hidden → `NotFoundException`; rule broken →
  `ConflictException`; malformed input → `BadRequestException` (or let `@Valid` do it).
- A 500 is always a bug. The message is generic on purpose; the log has the stack trace.
- Never catch `Exception` in a controller or service just to "be safe".

## 4. Logging

- Use SLF4J: `LoggerFactory.getLogger(MyClass.class)`.
- **Do not put `requestId` in your log statements** — the filter's MDC entry adds it via the
  log pattern `%5p [req=%X{requestId:-}]`.
- One access line per request is written by the filter:
  `INFO [req=5f0c...] c.c.common.web.RequestIdFilter : POST /api/submissions -> 201 (42 ms)`
- Log levels: `ERROR` = we need to act (unexpected failure); `WARN` = expected but abnormal
  (database down); `INFO` = lifecycle events; `DEBUG` = development detail.
- Never log passwords, tokens, source code bodies or other personal data.

## 5. Configuration

| File | When it applies | Contains |
|---|---|---|
| `application.yml` | always | shared settings, `spring.profiles.default: local` |
| `application-local.yml` | default (no env) | localhost DB defaults, DEBUG for `com.codeevalx`, health details on |
| `application-test.yml` | `@ActiveProfiles("test")` in tests | placeholder DB, quiet logs |
| `application-prod.yml` | `SPRING_PROFILES_ACTIVE=prod` | **required** env vars for DB, health details hidden, INFO |

- Environment-specific values live in profile files, never in code.
- Production never falls back to a localhost default: missing `DB_URL` must fail startup.
- `.env.example` documents every variable; `.env` is never committed.
- Tests use the `test` profile and never require a running database.

## 6. Tests

| Kind | Annotation | Starts | Use for |
|---|---|---|---|
| Unit | none (plain JUnit + Mockito) | nothing | service logic, pure functions |
| Web slice | `@WebMvcTest(...)` | MVC only, no DB | controller + error contract HTTP behaviour |
| Context | `@SpringBootTest` + `@ActiveProfiles("test")` | whole app | wiring smoke test |

- Test names describe behaviour: `returnsDownWhenTheConnectionFails`.
- One behaviour per test; arrange → act → assert.
- Test-only controllers live in test sources (`GlobalExceptionHandlerTest.TestController`)
  so tests never add endpoints to production.
- Every new endpoint or error branch gets a test before its milestone closes.

## 7. Style

- `./mvnw spotless:apply` formats Java (Google Java Format, 2-space indent).
- `./mvnw verify` runs format check + tests; CI fails on unformatted code.
- Constructor injection only. No Lombok. No field injection.
- Records for DTOs; classes only when behaviour is needed.
