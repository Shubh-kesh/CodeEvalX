# Milestone template

Copy this file to `Mxx-<slug>.md`, fill it in **before** writing code, then freeze it.

---

```markdown
# Milestone NN — <title>

Status: DRAFT | FROZEN (<date>) | DONE (<date>)
Branch: milestone/NN-<slug>
Tag: v0.N.0

## Goal (one sentence)
<What will be true at the end of this milestone that is not true now.>

## In scope
- ...

## Out of scope
- ... (any idea that appears during the milestone goes to docs/backlog.md instead)

## Concepts to learn
- ...

## Acceptance checklist
Each line must be checkable by running a command or clicking a screen.
- [ ] ...

## API changes
| Method | Path | Auth | Notes |
|---|---|---|---|

## Schema changes
<migration files, tables touched>

## Diagrams to update
- docs/architecture/...

## Decisions to record (ADR)
- ADR-00xx ...

## Testing activity (mandatory — fill before release)
Record every layer that changed. Use real commands and observed results, not "looks fine".

| Layer | What was tested | How (command / click path) | Result + date |
|---|---|---|---|
| Automated | unit / slice / context suites, formatter, build | e.g. `./mvnw verify` → N tests | pass/fail |
| Client → backend | HTTP status, headers, body | `curl -i ...` or browser network tab | observed status + body |
| Backend → DB | queries, migrations, constraints, up/down DB | command + row/constraint check | observed |
| Frontend → backend | UI calls API through proxy, loading/error states | click path in browser | observed |
| Failure paths | validation 400, 404, 409, 500, auth failures, DB down | command/click | observed |
| Gaps | what was NOT tested and why | — | — |

### Reviewer manual test plan
1. Prerequisite commands (e.g. `docker compose up -d db`)
2. Numbered steps with exact command/click and expected output
3. Reset/cleanup step

## Recap (fill at the end)
### What I built
### What I learned
### What I would do differently
```
