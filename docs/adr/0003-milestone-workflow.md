# ADR-0003 — Milestone workflow

- **Status:** Accepted
- **Date:** 2026-12-06
- **Milestone:** M0

## Context

This project is built to be **learned from**, possibly by someone reconstructing it later
or teaching it. Ad-hoc development would produce a working app with an unreadable history.

## Decision

1. The project is split into milestones (`docs/milestones/Mxx-*.md`).
2. Each milestone starts with a **freeze**: scope, acceptance checklist, API/schema changes
   and diagrams-to-update are written down and not changed afterwards.
3. Work happens on `milestone/xx-slug`, one branch per milestone.
4. Commits follow Conventional Commits and mirror the order code was written.
5. A milestone is merged only when every checklist item is demonstrably true.
6. Each merge is tagged `v0.x.0` and the milestone file gets a **Recap** section.
7. Architecture diagrams are updated in the same branch as the structural change.

## Why a freeze, not just a plan

A plan describes intent. A freeze creates a **contract**: it is now legitimate to say "that
is a good idea, put it in the backlog". Without it, every milestone grows until it stops
shipping — the most common failure mode for self-taught projects.

## Consequences

- Slightly more writing per milestone (~one page).
- Ideas are never lost, only deferred (`docs/backlog.md`).
- Re-reading `git log --first-parent main` gives a table of contents for the whole project.
