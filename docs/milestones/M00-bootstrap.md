# Milestone 00 — Bootstrap & vertical slice

Status: **FROZEN** (2026-12-06)
Branch: `milestone/00-bootstrap`
Tag: `v0.0.1`

## Goal

Prove that browser, API and database can talk to each other — with one endpoint, one screen,
and a real database query — before any business logic exists.

## In scope

- Standalone git repository with a clean, replayable commit history.
- `backend/`: Spring Boot 4 skeleton with a health endpoint.
- `frontend/`: React + TypeScript SPA that renders the health status.
- `docker-compose.yml` providing PostgreSQL locally.
- `docs/` skeleton: requirements draft, glossary, backlog, ADRs 0001–0003, architecture
  context + container diagrams, milestone workflow.
- CI workflow that builds and tests both apps.

## Out of scope

- Authentication, users, roles.
- Problems, test cases, submissions.
- JPA entities, Flyway migrations (they start in M3).
- Tailwind / TanStack Query (M6).
- Anything to do with running code (M7–M8).

## Concepts to learn

1. **Client–server** — the browser is not the app; it asks a server for data.
2. **HTTP request/response** — method, path, status code, headers, JSON body.
3. **Ports and the dev proxy** — why `:5173` talks to `:8080` via `/api` without CORS pain.
4. **Layered backend** — controller → service → database, and what belongs where.
5. **Dependency injection** — the framework constructs your objects and hands you what you need.
6. **Configuration** — the same code runs locally and in CI through environment variables.
7. **Docker Compose** — infrastructure defined as code, started with one command.
8. **A vertical slice** — one thin path through every tier, working end-to-end.

## Acceptance checklist

- [ ] `git branch` shows `milestone/00-bootstrap`; history reads as a sequence of small commits.
- [ ] `docker compose up -d db` starts PostgreSQL; `docker compose ps` reports healthy.
- [ ] `cd backend && ./mvnw test` passes with no local Maven installed.
- [ ] `curl -s localhost:8080/api/health` returns `"api":"UP"` and `"database":"UP"`.
- [ ] Stopping the database makes the endpoint return `"database":"DOWN"` **without** the API crashing.
- [ ] `cd frontend && npm run build` succeeds.
- [ ] `npm run dev` shows a page where API ✅ and DB ✅ are both green.
- [ ] `.env.example` documents every variable the app reads; no secret is committed.
- [ ] `docs/architecture/containers.md` matches what actually runs.
- [ ] A GitHub Actions run builds backend and frontend.
- [ ] `main` is tagged `v0.0.1`.

## Testing activity

Recorded 2026-12-06 (backfilled 2026-12-30). Layers changed: PostgreSQL connectivity,
Spring Boot backend, React frontend, Vite dev proxy.

| Layer | What was tested | How | Result |
|---|---|---|---|
| Automated | 5 backend tests — health service UP/DOWN, controller contract, context loads | `cd backend && ./mvnw test` | pass, 0 failures |
| Backend → DB | `SELECT 1` through the JDBC pool reports database UP | `curl -s localhost:8080/api/health` | `{"api":"UP","database":"UP","version":"0.0.1"}` |
| Backend → DB (failure) | API survives DB outage and reports DOWN | `docker compose stop db`, hit `/api/health`, `docker compose start db` | `{"api":"UP","database":"DOWN",...}`, API did not crash, back to UP after restart |
| Frontend build | TypeScript + Vite production build succeeds | `cd frontend && npm run build` | success |
| Frontend → backend | React health panel reads API through Vite proxy (no CORS) | `npm run dev`, open `http://localhost:5173` | API ✅ and DB ✅ both green; `GET :5173/api/health` returned same payload |
| CI | Backend + frontend build/test job | GitHub Actions run | green |

### Gaps
- No browser automation; frontend checks were manual.
- No database tables yet (M3).

## API changes

| Method | Path | Auth | Response |
|---|---|---|---|
| GET | `/api/health` | none | `{ "api": "UP", "database": "UP", "version": "..." }` |
| GET | `/actuator/health` | none | Spring Boot's own health aggregate |

## Schema changes

None. `SELECT 1` is used deliberately — it proves connectivity without inventing tables
before the domain model is agreed (M1/M3).

## Diagrams to update

- `docs/architecture/context.md` (created)
- `docs/architecture/containers.md` (created)
- `docs/architecture/er.md` (draft placeholder — becomes real at M3)

## Decisions to record

- ADR-0001 — technology stack
- ADR-0002 — repository layout
- ADR-0003 — milestone workflow

## Ports and environment

| Thing | Value |
|---|---|
| API | `http://localhost:8080` |
| Web | `http://localhost:5173` |
| DB | `localhost:5432`, database `codeevalx`, user `codeevalx` |

## Recap

### What I built
- One repository, three top-level areas (`backend/`, `frontend/`, `docs/`).
- A Spring Boot 4 API with `GET /api/health` that reports both API and database status.
- A React 19 + TypeScript SPA that renders that status, with loading / ok / error states.
- PostgreSQL 16 via Docker Compose, health-checked and started with one command.
- A dev proxy so the browser never makes a cross-origin request.
- CI that builds and tests both apps.

### What I learned
- A vertical slice is worth more than three half-finished layers.
- `SELECT 1` is enough to prove connectivity, and a health endpoint should *report*
  failure rather than throw — the UI needs to distinguish "API up, DB down".
- The Vite proxy removes CORS from local development entirely.
- Case-insensitive filesystems can silently delete files when renaming by case.

### What I would do differently
- Nothing structural. If this milestone were repeated: add a `docs/learn` note *before*
  writing the code, so the explanation drives the implementation rather than describing it.

### Evidence (verified locally on 2026-12-06)
```
GET /api/health -> {"api":"UP","database":"UP","version":"0.0.1"}
stop db         -> {"api":"UP","database":"DOWN","version":"0.0.1"}
start db        -> {"api":"UP","database":"UP","version":"0.0.1"}
GET :5173/api/health (through Vite proxy) -> same payload
./mvnw test -> 5 tests, 0 failures
npm run build -> success
```
