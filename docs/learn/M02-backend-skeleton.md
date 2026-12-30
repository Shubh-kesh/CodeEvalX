# M2 — Backend skeleton: the plumbing every feature shares

M0 built one endpoint. M2 builds the **rules around every endpoint**: how errors look, how
requests are traced, how the app is configured per environment. No new features — and that
is exactly the point.

---

## 0. What you should be able to explain afterwards

1. What a **cross-cutting concern** is, and why it is decided once.
2. Why services **throw** exceptions and controllers never build error responses.
3. What `@RestControllerAdvice` does and how a framework exception reaches it.
4. What a **filter** is and what **MDC** is for.
5. Why production configuration has **no defaults**.
6. The difference between a unit test, a web-slice test and a context test.
7. Why a formatter is enforced by the build.

---

## 1. Cross-cutting concerns

Some decisions are not about one feature. Every endpoint needs:

- a consistent error response
- a way to find its logs
- configuration that changes per environment

These are **cross-cutting concerns**. If each feature solved them on its own, you would get
five error shapes, three logging formats and a frontend full of special cases. So we solve
them once in `common/` before the features arrive.

```
feature A ─┐
feature B ─┼──►  common/error   (one error shape)
feature C ─┘     common/web     (one request id + log line)
```

---

## 2. Errors: stop returning maps

Before M2, a controller author might write:

```java
if (problem == null) {
  return ResponseEntity.status(404).body(Map.of("error", "not found"));
}
```

Three features later the bodies are `{"error":...}`, `{"message":...}` and `{"msg":...}`.
The frontend cannot write one handler. The fix is a **rule**, not discipline:

> **Services throw. Services never know about HTTP. One class converts exceptions to responses.**

```
Service:      throw new NotFoundException("Problem 99 not found");
                   │
                   ▼
GlobalExceptionHandler:  ApiException → 404 + ApiError JSON
```

### The classes

| Class | Role |
|---|---|
| `ErrorCode` | the complete list of error codes, each with its HTTP status |
| `ApiException` | base exception; carries an `ErrorCode` |
| `NotFoundException`, `ConflictException`, `BadRequestException` | speak the language of the domain |
| `GlobalExceptionHandler` | `@RestControllerAdvice` — the only place that maps exceptions to HTTP |
| `ApiError` | the JSON body, always the same shape |

Why an abstract base + subclasses? Because `throw new ConflictException("Email already
registered")` reads like the rule, while `throw new ApiException(CONFLICT, 409, ...)`
repeats plumbing. Adding a failure mode = adding one `ErrorCode` + one subclass if needed.

### Handlers you did not write

`GlobalExceptionHandler` also handles **framework** exceptions:

- `MethodArgumentNotValidException` → `@Valid` failed → 400 + `fieldErrors`
- `HttpMessageNotReadableException` → body isn't JSON → 400
- `NoResourceFoundException` → unknown route → 404
- `Exception` → anything else → 500

That last one is the safety net. Look at what it does:

```java
log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
return build(ErrorCode.INTERNAL_ERROR, "Internal server error", request, List.of());
```

The stack trace goes to the **server log**. The client gets one sentence. A 500 must never
tell an attacker which library, query or file failed.

### `fieldErrors` disappears when empty

`ApiError` is annotated `@JsonInclude(NON_EMPTY)`. A 404 body has no `"fieldErrors": []`
noise; a validation error has the array. The **type** stays the same — only the empty
property is omitted.

---

## 3. Request tracing: one id to follow one request

### The problem

A user clicks "Submit", sees "Internal server error", and reports it. You open the log
file: 400 lines from 30 concurrent requests. Which lines are theirs?

### The solution

Every request gets an **id** at the moment it enters:

```
RequestIdFilter (first thing in the chain)
  1. read X-Request-Id from the client — accept only if safe ([A-Za-z0-9_-]{8,64})
  2. otherwise generate a UUID
  3. MDC.put("requestId", id)          ← every log line now includes it
  4. response.setHeader("X-Request-Id", id)
  5. chain.doFilter(...)               ← controller / service run
  6. log: GET /api/nope -> 404 (3 ms)  ← one access line
  7. MDC.remove("requestId")           ← in finally!
```

The **MDC** (Mapped Diagnostic Context) is a per-thread map that the logging pattern can
read. Our log pattern is:

```
%5p [req=%X{requestId:-}]
```

so a log line looks like:

```
INFO  [req=5f0c2a1e-...] c.c.common.web.RequestIdFilter : GET /api/health -> 200 (4 ms)
```

The error JSON carries the same id, so a bug report with the `requestId` leads straight to
the exact log lines.

**Why `finally`?** Web servers reuse threads. If you forget to remove the MDC entry, the
next request handled by that thread inherits the previous id — logs start lying.

**Why validate the client's id?** It lands in logs. A header like `abc\nINFO fake line`
would let someone forge log entries. Only a short, safe pattern is accepted; anything else
is replaced by a server-generated UUID.

### Where the filter runs

```
Client
  │
  ▼
RequestIdFilter ──► DispatcherServlet ──► Controller ──► Service ──► Repository ──► DB
  │                                         │
  │                                         └─ throws ─► GlobalExceptionHandler ─► ApiError
  ▼
access log + response header
```

A **filter** runs outside Spring MVC, before any controller. That is why it can wrap the
whole request in a timer and set headers even when the controller fails.

---

## 4. Configuration: one jar, many environments

Same code must run on your laptop, in tests, and in production — with different values.
Spring profiles solve this.

| File | Applies when | Holds |
|---|---|---|
| `application.yml` | always | shared settings, `spring.profiles.default: local` |
| `application-local.yml` | default | localhost DB defaults, DEBUG logs, health details |
| `application-test.yml` | `@ActiveProfiles("test")` | placeholder DB, quiet logs |
| `application-prod.yml` | `SPRING_PROFILES_ACTIVE=prod` | DB env vars **without defaults**, INFO logs |

The important lesson is in `prod`:

```yaml
url: ${DB_URL}
```

No `:default`. If `DB_URL` is missing, the placeholder is never resolved and Spring
**fails at startup** while creating the datasource (`'url' must start with "jdbc"`).
Compare with `${DB_URL:jdbc:postgresql://localhost...}` which would silently connect a
production server to localhost — a bug you notice only after users complain.

> **Fail fast beats fail weird.** Local/dev may have defaults; production must state
> everything explicitly. Secrets never live in the repo.

And `spring.profiles.default: local` means `./mvnw spring-boot:run` works with zero env vars
— the learner-friendly default.

---

## 5. Logging levels in one line each

| Level | Means | Example |
|---|---|---|
| `ERROR` | someone must act | unexpected exception (500) |
| `WARN` | expected but abnormal | database health check failed |
| `INFO` | lifecycle | request finished, app started |
| `DEBUG` | developer detail | SQL parameters, branch decisions |

Never log passwords, tokens, or full source-code bodies.

---

## 6. Testing the backend

| Kind | What starts | Speed | Tests what |
|---|---|---|---|
| **Unit** | nothing (plain JUnit + Mockito) | ms | one class's logic (`DatabaseHealthServiceTest`) |
| **Slice** | only the web layer (`@WebMvcTest`) | ~0.5 s | HTTP contract + error handling |
| **Context** | the whole app (`@SpringBootTest`) | slowest | wiring: does everything start? |

### Why a test-only controller?

To test "a `NotFoundException` becomes a 404 envelope", something must throw it over HTTP.
We could add `GET /api/demo/boom` to production… and leave a junk endpoint forever. Instead
`GlobalExceptionHandlerTest` declares a tiny `TestController` **inside the test class**.
Production code contains no demo routes.

```java
@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
class GlobalExceptionHandlerTest { ... }
```

`@WebMvcTest` only starts Spring MVC — no database, no services — so 10 tests run in
~0.2 seconds.

---

## 7. Formatting is a build check

Spotless + Google Java Format runs on `./mvnw spotless:apply` and **checks** during
`./mvnw verify` (which CI runs). Pull requests can't bikeshed spaces vs tabs; the build
already decided. Nobody's style is "wrong" — there is simply no style to argue about.

---

## 8. Experiments — break it on purpose

| Experiment | What you should see | Lesson |
|---|---|---|
| `curl -i localhost:8080/api/nope` | 404 with envelope **and** `X-Request-Id` header | Framework exceptions use the same envelope |
| `curl -i -H 'X-Request-Id: my-test-123456' localhost:8080/api/nope` | the same id back in header + body | Client id is echoed when safe |
| `curl -i -H 'X-Request-Id: x' localhost:8080/api/nope` | a generated UUID instead of `x` | Unsafe input replaced |
| Look at the API console line for the call above | `... GET /api/nope -> 404 (3 ms)` with `[req=<same id>]` | Access log + MDC |
| Start with `SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run` (no env) | startup fails: datasource URL is unresolved, not a `jdbc:` URL | Prod has no defaults |
| Remove `MDC.remove(...)` in `RequestIdFilter` | two log lines can show another request's id | Clean up thread-local state |
| Break the indentation in any Java file, run `./mvnw verify` | Spotless check fails | Formatting is enforced |

---

## 9. Exercises

**E1.** Add a new code `RATE_LIMITED` (HTTP 429) with a `RateLimitException`. Which files do
you touch? What would break if you also needed `fieldErrors` on it?

**E2.** The `GlobalExceptionHandler` handles `HttpMessageNotReadableException` as
`BAD_REQUEST` with a fixed message. Why is the fixed message safer than
`ex.getMessage()`?

**E3.** `ApiError.of(code, message, path, requestId)` exists next to the 5-argument
overload. Why does the 4-argument one pass `List.of()` instead of `null`? What would happen
to `@JsonInclude(NON_EMPTY)` if it were `null`? (Hint: empty vs null.)

**E4.** `RequestIdFilter` runs `@Order(HIGHEST_PRECEDENCE)`. Name one thing that would go
wrong if a database-access filter ran before it and logged an error.

**E5.** `prod` reads `${DB_URL}` with no default. What error do you get when it's missing?
Why is failing at startup better than failing on the first `/api/health` call?

**E6.** The test profile has a fake DB URL that is never used. Why is it still needed for
`@SpringBootTest`? (Hint: `spring-boot-starter-jdbc` wants to configure a datasource.)

**E7.** Why is the access-log line written **after** `chain.doFilter` instead of before?
What could go wrong if you logged before the call?

**E8.** Design: a user's submission triggers an AI review in another thread. The review
thread logs an error. Which `requestId` should that log carry — if it has one at all?
What does this tell you about the limits of MDC?

---

## 10. Self-check

1. Why do services throw instead of returning error responses?
2. What does `@RestControllerAdvice` do?
3. Where does a 500's stack trace go, and what does the client see?
4. What is MDC and why must it be cleared in `finally`?
5. Why does `prod` have no default DB URL?
6. What is the difference between `@WebMvcTest` and `@SpringBootTest`?
7. Why did the tests need a test-only controller?
8. Which command fails if a Java file is not formatted?

---

## 11. What we deliberately did *not* build

No tables, no JPA, no auth, no new endpoints, no frontend changes. M3 turns the frozen ER
model into real Flyway migrations and entities; M4 adds the first real feature (auth) —
and it will plug into the error contract and request ids built here without rewriting them.
