# API Endpoints — v1 sketch

Status: **frozen as a sketch at M1** — 2026-12-30
This is the complete list of resources v1 will expose. Request and response **bodies**
are frozen per milestone, next to the code that implements them (M4 onward), and
documented in `docs/api/openapi.yaml` from M4.

## Conventions

| Rule | Value |
|---|---|
| Base path | `/api` |
| Format | JSON only (`Content-Type: application/json`) |
| Auth | `Authorization: Bearer <token>` (JWT, obtained from `/api/auth/login`) |
| Errors | Frozen envelope — see [`error-contract.md`](./error-contract.md) (includes `requestId` and optional `fieldErrors`) |
| Tracing | Every response carries `X-Request-Id`; a client-supplied safe id is echoed |
| Not found vs forbidden | `404` when the resource does not exist **or** the caller may not know it exists; `403` only when the caller can see the resource but not act |
| Validation | `400` with field-level messages |
| Conflict | `409` for rule violations (duplicate email, problem has submissions, …) |
| Pagination | `page`, `size`, `sort` query params on all list endpoints (default `size=20`) |

## Endpoint list

### Auth — `STUDENT`, `FACULTY`, anonymous

| Method | Path | Access | Purpose | Story |
|---|---|---|---|---|
| `POST` | `/api/auth/register` | anonymous | Create a `STUDENT` account | US-1 |
| `POST` | `/api/auth/login` | anonymous | Exchange email + password for a token | US-1 |
| `GET` | `/api/auth/me` | any signed-in | The caller's own profile | US-1 |

### Student — problems they were assigned

| Method | Path | Access | Purpose | Story |
|---|---|---|---|---|
| `GET` | `/api/problems` | `STUDENT` | Problems assigned to my batches, with my progress | US-2 |
| `GET` | `/api/problems/{id}` | `STUDENT` | Statement, limits, **public** test cases | US-2 |

### Student — submissions

| Method | Path | Access | Purpose | Story |
|---|---|---|---|---|
| `POST` | `/api/submissions` | `STUDENT` | Submit Java source for an assigned problem → `201`, status `PENDING` | US-3 |
| `GET` | `/api/submissions` | `STUDENT` (own) · `FACULTY` (own batches) | List submissions; filters: `problemId`, `batchId`, `studentId`, `status` | US-3, US-6 |
| `GET` | `/api/submissions/{id}` | owner student · faculty of the batch | Status, score, per-test results | US-3, US-4 |
| `GET` | `/api/submissions/{id}/review` | owner student · faculty of the batch | AI review (`PENDING` until ready) | US-4 |

### Faculty — problem management (own problems only)

| Method | Path | Access | Purpose | Story |
|---|---|---|---|---|
| `GET` | `/api/faculty/problems` | `FACULTY` | My problems | US-5 |
| `POST` | `/api/faculty/problems` | `FACULTY` | Create a problem → `201` | US-5 |
| `GET` | `/api/faculty/problems/{id}` | `FACULTY` owner | Problem **including hidden** test cases | US-5 |
| `PUT` | `/api/faculty/problems/{id}` | `FACULTY` owner | Edit statement, difficulty, limits | US-5 |
| `DELETE` | `/api/faculty/problems/{id}` | `FACULTY` owner | Delete; `409` if submissions exist | US-5 |
| `POST` | `/api/faculty/problems/{id}/test-cases` | `FACULTY` owner | Add a test case | US-5 |
| `PUT` | `/api/faculty/test-cases/{id}` | `FACULTY` owner | Edit a test case | US-5 |
| `DELETE` | `/api/faculty/test-cases/{id}` | `FACULTY` owner | Delete; `409` if used in a result | US-5 |

### Faculty — batches and assignments

| Method | Path | Access | Purpose | Story |
|---|---|---|---|---|
| `GET` | `/api/faculty/batches` | `FACULTY` | My batches | US-6 |
| `POST` | `/api/faculty/batches` | `FACULTY` | Create a batch | US-6 |
| `GET` | `/api/faculty/batches/{id}` | `FACULTY` owner | Batch detail with members and assignments | US-6 |
| `DELETE` | `/api/faculty/batches/{id}` | `FACULTY` owner | Delete batch (cascades members + assignments) | US-6 |
| `POST` | `/api/faculty/batches/{id}/members` | `FACULTY` owner | Add a student by email | US-6 |
| `DELETE` | `/api/faculty/batches/{id}/members/{studentId}` | `FACULTY` owner | Remove a student | US-6 |
| `POST` | `/api/faculty/batches/{id}/assignments` | `FACULTY` owner | Assign one of my problems to this batch | US-6 |
| `DELETE` | `/api/faculty/batches/{id}/assignments/{assignmentId}` | `FACULTY` owner | Un-assign | US-6 |

### Faculty — analytics

| Method | Path | Access | Purpose | Story |
|---|---|---|---|---|
| `GET` | `/api/faculty/batches/{id}/analytics` | `FACULTY` owner | Per-problem pass rates, per-student progress | US-6 |
| `GET` | `/api/faculty/batches/{id}/students/{studentId}` | `FACULTY` owner | One student's submissions in this batch | US-6 |

### Platform

| Method | Path | Access | Purpose | Since |
|---|---|---|---|---|
| `GET` | `/api/health` | anonymous | API + database status | M0 |
| `GET` | `/actuator/health` | anonymous (dev) | Spring Boot health aggregate | M0 |

## Why the `/faculty/` prefix?

The same noun means different things by role:

- `GET /api/problems` for a student = *my assigned problems* (public cases only).
- `GET /api/faculty/problems` for faculty = *problems I authored* (hidden cases included).

Splitting the paths makes the access rule obvious at a glance and stops one handler from
having to behave differently per role. `GET /api/submissions/{id}` is the one intentional
shared path: both roles read the same resource, scoped by ownership.

## Not in the sketch (deliberately)

- `PATCH` partial updates — `PUT` with a full body is easier to validate for a first project.
- Bulk test-case import — M5 can add `POST /api/faculty/problems/{id}/test-cases/bulk` if needed.
- Admin routes — deferred (D3).
- SSE/WebSocket for live verdict updates — M7 polls; M9 may add `GET /api/submissions/{id}/events`.
