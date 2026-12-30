# API Error Contract

Status: **FROZEN v1** — 2026-12-30 (M2)
Applies to **every** endpoint, present and future. Implemented by
`com.codeevalx.common.error.GlobalExceptionHandler`.

## The shape

Every non-2xx response has this JSON body and nothing else:

```json
{
  "timestamp": "2026-12-30T10:15:30.123Z",
  "status": 400,
  "code": "VALIDATION_FAILED",
  "message": "Request validation failed",
  "path": "/api/faculty/problems",
  "requestId": "5f0c2a1e-8c9d-4f0e-a1b2-3c4d5e6f7a8b",
  "fieldErrors": [
    { "field": "title", "message": "must not be blank" }
  ]
}
```

| Field | Type | Notes |
|---|---|---|
| `timestamp` | ISO-8601 instant (UTC) | When the error was produced |
| `status` | integer | HTTP status, duplicated in the body for clients that log only bodies |
| `code` | string | Stable machine-readable code from the table below |
| `message` | string | Human-readable, safe to show to a user |
| `path` | string | The request URI that failed |
| `requestId` | string | Same value as the `X-Request-Id` response header; quote it in bug reports |
| `fieldErrors` | array, **omitted when empty** | `{ field, message }` pairs from bean validation |

The `X-Request-Id` **response header is always present**, on success and on error.

## Codes

| Code | HTTP | Meaning | Triggered by |
|---|---|---|---|
| `BAD_REQUEST` | 400 | Body missing, not JSON, wrong JSON type, or invalid argument | `BadRequestException`, unreadable body |
| `VALIDATION_FAILED` | 400 | `@Valid` failed on a request body | `MethodArgumentNotValidException` |
| `NOT_FOUND` | 404 | Resource does not exist, caller may not know it exists, or no such route | `NotFoundException`, unknown route |
| `CONFLICT` | 409 | Request is well-formed but breaks a domain rule | `ConflictException` |
| `INTERNAL_ERROR` | 500 | Unexpected server failure | Any uncaught exception |

`UNAUTHORIZED` (401) and `FORBIDDEN` (403) are added in M4 together with security.

## Examples

**Malformed JSON → 400**

```json
{
  "timestamp": "2026-12-30T10:15:30.123Z",
  "status": 400,
  "code": "BAD_REQUEST",
  "message": "Request body is missing or malformed",
  "path": "/api/submissions",
  "requestId": "..."
}
```

**Unknown route → 404**

```json
{
  "timestamp": "2026-12-30T10:15:30.123Z",
  "status": 404,
  "code": "NOT_FOUND",
  "message": "No endpoint GET /api/nope",
  "path": "/api/nope",
  "requestId": "..."
}
```

**Duplicate email → 409**

```json
{
  "timestamp": "2026-12-30T10:15:30.123Z",
  "status": 409,
  "code": "CONFLICT",
  "message": "Email already registered",
  "path": "/api/auth/register",
  "requestId": "..."
}
```

**Unexpected failure → 500 (see the rule below)**

```json
{
  "timestamp": "2026-12-30T10:15:30.123Z",
  "status": 500,
  "code": "INTERNAL_ERROR",
  "message": "Internal server error",
  "path": "/api/faculty/problems",
  "requestId": "..."
}
```

## Rules

1. **Nothing else is ever returned on error.** No Spring default `{"timestamp","error","path"}`
   body, no HTML error page, no stack trace.
2. **A 500 says only `Internal server error`.** The real cause, class name and stack trace go
   to the server log (searchable by `requestId`), never to the client.
3. **Domain exceptions carry meaning, not HTTP.** Services throw `NotFoundException`,
   `ConflictException`, `BadRequestException`; only `GlobalExceptionHandler` turns them into
   status codes.
4. **Validation reports every broken field**, sorted by field name, so tests are deterministic.
5. **`fieldErrors` disappears** on errors that are not field validation.
6. **Codes are stable.** Clients may branch on `code`; renaming one is a breaking change.

## How to add a failure mode

1. Add a value to `ErrorCode` with its `HttpStatus` and default message.
2. If it needs its own exception type, add a subclass of `ApiException`.
3. Throw it from a service. Do **not** write a new `@ExceptionHandler` unless the failure
   comes from the framework (not from your code).
4. Add a test in `GlobalExceptionHandlerTest`.
