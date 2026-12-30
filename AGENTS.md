# AGENTS.md

Instructions for AI assistants (and humans) working in this repository.
Keep this file short, factual and current. If a rule here becomes wrong, fix it in a PR.

## What this project is

CodeEvalX: a coding assessment platform. Java/Spring Boot API, React/TypeScript SPA,
PostgreSQL. Built incrementally, one milestone per git branch.

## Stack (do not silently change)

| Layer | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.x (Web MVC, JDBC now, JPA from M3) |
| Build | Maven wrapper (`./mvnw`) — never require a system Maven |
| Database | PostgreSQL 16+ |
| Migrations | Flyway, SQL-first (from M3) |
| Frontend | React 19 + TypeScript + Vite |
| Styling | Tailwind CSS |
| Server state | TanStack Query |
| Tests | JUnit 5, Spring Boot Test slices, Testcontainers (from M3) |

## Commands

```bash
# backend
cd backend && ./mvnw test
cd backend && ./mvnw spotless:apply      # format Java (google-java-format)
cd backend && ./mvnw verify              # format check + tests (what CI runs)
cd backend && ./mvnw spring-boot:run

# frontend
cd frontend && npm run dev
cd frontend && npm run build
cd frontend && npm run lint

# infrastructure
docker compose up -d db
docker compose down
```

## Backend conventions

- Package by **feature**, not by technical layer:
  `com.codeevalx.health`, `com.codeevalx.problem`, `com.codeevalx.submission`.
- Layers inside a feature: `*Controller` → `*Service` → `*Repository` → entity/DTO.
- Controllers do HTTP only: validate, delegate, map to DTO. No business logic.
- Never return a JPA entity from a controller. Use DTOs (Java `record`).
- Business errors are thrown as domain exceptions that extend `ApiException`; the single
  `GlobalExceptionHandler` in `common/error` maps them to the frozen envelope in
  `docs/api/error-contract.md`. Never build error responses in a controller.
- Every request has a request id (`common/web/RequestIdFilter`): it is in the MDC, the
  `X-Request-Id` response header and error bodies. Do not add it to log lines manually.
- Cross-cutting code shared by features lives under `com.codeevalx.common`. If only one
  feature uses it, it stays in that feature.
- Configuration comes from environment variables with safe local defaults
  (`application.yml` + profile files + `.env.example`). **Never commit secrets.**
  `prod` profile must have no defaults for DB settings.
- Schema changes only through Flyway migrations. Never `ddl-auto=update`.
- Prefer constructor injection. No field injection. No Lombok in teaching code —
  explicit code is easier to explain.
- Every endpoint gets at least one test before the milestone is closed.

## Frontend conventions

- TypeScript strict mode. No `any`.
- `src/api/` holds typed fetch wrappers; components never call `fetch` directly.
- Server state lives in TanStack Query. Local UI state stays in the component.
- One folder per feature under `src/features/`, shared UI under `src/components/`.
- Environment access only through `import.meta.env.VITE_*`.

## Git workflow

- `main` is always runnable and tagged at each milestone (`v0.0.1`, `v0.1.0`, ...).
- One branch per milestone: `milestone/00-bootstrap`.
- Conventional Commits: `feat(api): ...`, `fix(web): ...`, `docs: ...`, `chore: ...`.
- Commits mirror the order the code was written. Small and readable beats one big commit.
- Merge a milestone branch only when every box in `docs/milestones/Mxx-*.md` is ticked.

## Scope discipline

- Requirement changes during a milestone go to `docs/backlog.md`, **not** into the branch.
- Every milestone records its **testing activity** in `docs/milestones/Mxx-*.md` before
  release: automated suites, client→backend HTTP checks, backend→DB checks,
  frontend→backend checks, failure paths, gaps, and a reviewer manual test plan with
  exact commands/clicks and expected results. Update the table with observed results, not
  intentions. No milestone is done without this section.
- New architectural decisions get an ADR in `docs/adr/`.
- Any milestone that changes structure must update `docs/architecture/` in the same PR.

## Never do this

- Commit `.env`, API keys, or database passwords.
- Add a dependency without a reason recorded in the PR description.
- Introduce microservices, Kafka, Kubernetes before M8/M12.
- Use `ddl-auto` for schema management.
- Leave `main` in a state that does not build and pass tests.
