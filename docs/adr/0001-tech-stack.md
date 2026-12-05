# ADR-0001 — Technology stack

- **Status:** Accepted
- **Date:** 2026-12-06
- **Milestone:** M0

## Context

We are building a full-stack coding assessment platform, primarily as a learning vehicle
for developers who know theory but have not built a production-shaped system. The stack
must be the one a hiring manager would recognise, while staying small enough to reason
about end-to-end.

## Decision

| Layer | Choice |
|---|---|
| Backend | Java 21 + Spring Boot 4 |
| Build | Maven (wrapper committed) |
| Database | PostgreSQL |
| Migrations | Flyway (SQL-first) |
| Frontend | React 19 + TypeScript + Vite |
| Styling | Tailwind CSS |
| Server state | TanStack Query |
| Sandbox | Docker containers |

## Rationale

- **Spring Boot** is the default Java web stack: dependency injection, MVC, security and
  data access are all first-class, and failure modes are well documented.
- **Maven wrapper** removes "install Maven first" friction and pins the build tool version.
  Maven's explicit XML is easier to read than Gradle's DSL for a first project.
- **PostgreSQL** gives relational integrity, JSONB for AI payloads, and window functions
  for analytics — one database covers the whole product.
- **TypeScript** catches the class of bug that hurts most in a frontend: an API contract
  drifting away from the UI.
- **Vite** is the modern default; minimal configuration, fast feedback.
- **Docker** is the only realistic way to run untrusted student code on a shared machine.

## Consequences

- Two languages and two toolchains to maintain.
- Spring Boot 4 is newer than most tutorials; we pin the version and rely on this repo's
  docs as the source of truth.
- Docker becomes a hard prerequisite for the runner milestones (M8+), not for M0–M7.

## Alternatives rejected

- **Node/Express backend** — simpler, but abandons the Java/Spring learning goal.
- **Gradle** — fine, but harder to read for a first project.
- **MySQL** — PostgreSQL's JSONB and analytics are a better fit.
- **Next.js** — adds server-side rendering we do not need for an authenticated SPA.
