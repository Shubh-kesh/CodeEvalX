# CodeEvalX

AI-assisted coding evaluation and review platform.

Students submit Java solutions to programming problems. The platform compiles and runs
them against hidden test cases, records a verdict, and produces an AI review covering
correctness, time/space complexity, code quality and personalized feedback. Faculty get
batch-level and student-level performance analytics.

> Learning-first project. Every milestone is a separate git branch and tag, so the
> history of this repository doubles as a course you can replay.

## Current status

| Milestone | Title | Status |
|---|---|---|
| M0 | Bootstrap & vertical slice | ✅ done — `v0.0.1` |
| M1 | Requirements & domain model | ✅ done — `v0.1.0` |
| M2 | Backend skeleton | ✅ done — `v0.2.0` |
| M3 | Database layer | ⬜ |
| M4 | Auth & RBAC | ⬜ |
| M5 | Problems & test cases | ⬜ |
| M6 | Frontend foundation | ⬜ |
| M7 | Submission intake + naive runner | ⬜ |
| M8 | Docker sandbox runner | ⬜ |
| M9 | Async pipeline | ⬜ |
| M10 | AI review | ⬜ |
| M11 | Faculty analytics | ⬜ |
| M12 | Hardening & release | ⬜ |

## Quick start

Requirements: Java 21, Node 20+, Docker, Docker Compose.

```bash
# 1. Database
docker compose up -d db

# 2. API  (http://localhost:8080)
cd backend
./mvnw spring-boot:run

# 3. Web  (http://localhost:5173)
cd frontend
npm install
npm run dev
```

Sanity checks:

- API: <http://localhost:8080/api/health>
- Web: <http://localhost:5173> → shows API ✅ / DB ✅

## Repository layout

```
backend/    Spring Boot API (Java 21, Maven)
frontend/   React + TypeScript SPA (Vite)
docs/       Requirements, ADRs, architecture diagrams, milestone specs, learning notes
```

## Documentation

| Path | What it is |
|---|---|
| `docs/00-requirements.md` | Vision, personas, scope, user stories |
| `docs/01-glossary.md` | Ubiquitous language (verdict, AC, TLE, ...) |
| `docs/backlog.md` | Ideas we deliberately deferred |
| `docs/adr/` | Architecture Decision Records — why we chose what we chose |
| `docs/architecture/` | C4-style diagrams as Mermaid, versioned in git |
| `docs/milestones/` | Frozen scope + acceptance checklist per milestone |
| `docs/learn/` | Step-by-step teaching notes for each milestone |
