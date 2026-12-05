# ADR-0002 — Repository layout

- **Status:** Accepted
- **Date:** 2026-12-06
- **Milestone:** M0

## Context

We need to decide how the backend, frontend and documentation live together, and how the
git history supports "revisit any stage of development".

## Decision

**One repository**, three top-level areas:

```
backend/   Spring Boot API
frontend/  React SPA
docs/      requirements, ADRs, diagrams, milestone specs, learning notes
```

One branch per milestone, merged to `main` and tagged (`v0.0.1`, `v0.1.0`, ...).

## Rationale

- A full-stack change almost always touches API and UI together; one commit can capture the
  whole vertical slice, which is exactly the story we want to re-read later.
- Atomic versioning: an API contract and the client that consumes it can never drift by
  being on different tags.
- A single CI pipeline can enforce "frontend builds AND backend tests pass" together.
- Splitting into `codeevalx-api` / `codeevalx-web` repositories would add coordination cost
  with no benefit at this scale.

## Consequences

- CI must be path-aware later (avoid rebuilding the frontend for a docs-only change).
- Tooling at the root stays thin: no shared build system, each app keeps its own.
- If the runner (M8) becomes a genuinely independent deployable, it still lives in this repo
  under `backend/` until there is a real reason to split it out.

## Alternatives rejected

- **Polyrepo** — realistic at company scale, but kills the single-vertical-slice commit story.
- **Monorepo with a build orchestrator (Nx/Turborepo)** — unnecessary for two apps that do
  not share code yet.
