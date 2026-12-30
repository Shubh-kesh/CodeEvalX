# Architecture

Diagrams are written as **Mermaid** so they live in git, diff like code, and update with
the system. Read them in order:

1. `context.md` — who uses the system and what it talks to.
2. `containers.md` — the deployable/runnable pieces and the protocol between them.
3. `backend-conventions.md` — package layout, layers, request lifecycle, config profiles, logging, tests.
4. `er.md` — the data model (frozen v1 at M1; becomes SQL in M3).
5. `verdict-state-machine.md` — how a submission moves from `PENDING` to a final verdict.
6. `sequence-submit.md` — the submission flow end to end (added at M7).

> Rule: any milestone that changes structure updates these files **in the same branch**.
> `git log docs/architecture` is therefore a history of the system's design.

## Evolution

| Stage | Milestones | Shape |
|---|---|---|
| 0. Contract | M1 | Requirements, ER model, state machine, access matrix — docs only |
| 1. Monolith | M0, M2–M7 | SPA + one API + one database |
| 2. Sandbox | M8–M9 | + isolated runner worker + queue |
| 3. Intelligence | M10–M11 | + AI adapter + analytics |
| 4. Operations | M12 | + CI/CD, observability, deployment |
