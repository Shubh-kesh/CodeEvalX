# Milestone 01 — Requirements & domain model

Status: **FROZEN** (2026-12-30)
Branch: `milestone/01-requirements`
Tag: `v0.1.0`

## Goal

Turn the M0 draft into a frozen, testable contract: who uses the system, what they can
do, what the data looks like, and how a submission changes state — before writing a
single line of application code.

## In scope (docs only)

- Frozen `docs/00-requirements.md` v1: personas, scope, decisions D1–D5, six user stories
  with testable acceptance criteria, access matrix, NFRs, change log.
- Frozen domain model v1 (`docs/architecture/er.md`): nine tables, columns, constraints,
  delete rules, story → table mapping.
- Verdict state machine (`docs/architecture/verdict-state-machine.md`): states,
  transitions, evaluation order, scoring, invariants.
- API endpoint sketch (`docs/api/endpoints.md`): every v1 endpoint, its access rule and story.
- ADR-0004 recording the domain/scoring decisions.
- Glossary and backlog synced with the decisions.
- M01 learning notes for students.

## Out of scope

- Any Java, SQL, TypeScript or config change.
- Flyway migrations (M3).
- OpenAPI file with request/response schemas (starts at M4 with the first real endpoint).
- Admin role, password reset, extra languages (backlog).

## Concepts to learn

1. A requirement is a **testable statement**, not a wish.
2. User stories and acceptance criteria.
3. Nouns → entities, verbs → relationships, attributes → columns.
4. Cardinality (1:N, M:N) and why join tables exist.
5. State machines: states, transitions, invariants; "terminal means terminal".
6. Ownership and role-based access control; why the server enforces it.
7. API sketch as a resource list (method + path + access), before payload details.
8. A freeze = decision log + change log + backlog.

## Acceptance checklist

- [ ] `docs/00-requirements.md` is marked FROZEN v1; each of D1–D5 has a decision and a reason.
- [ ] All six user stories have acceptance criteria checkable by a test or a click.
- [ ] The access matrix covers every endpoint in `docs/api/endpoints.md`.
- [ ] Every entity in `er.md` appears in at least one story; every noun in the stories is an entity, a column, or explicitly computed.
- [ ] `verdict-state-machine.md` lists allowed transitions, forbidden ones, evaluation order, scoring and invariants.
- [ ] No open questions remain in the requirements doc; deferred ideas are in `docs/backlog.md`.
- [ ] `docs/learn/M01-requirements.md` explains the above for a beginner.
- [ ] Glossary defines partial score, assigned problem, public/hidden case, terminal state.
- [ ] Merged to `main` and tagged `v0.1.0`.

## Testing activity

Recorded 2026-12-30 (backfilled). M1 is docs-only: no executable code, schema, or endpoint
changed, so runtime tests are not applicable. Testing here means **review and consistency
checks** of the specification.

| Layer | What was tested | How | Result |
|---|---|---|---|
| Requirements | D1–D5 each have a decision, a reason and a change-log entry | manual review of `docs/00-requirements.md` | pass |
| User stories | all 6 stories have acceptance criteria checkable by test/click | manual review | pass |
| Access matrix | every endpoint in `docs/api/endpoints.md` maps to one matrix row | cross-check | pass |
| Data model | every ER table appears in a user story; every story noun classified as entity/column/computed | manual review of `er.md` + story map | pass |
| State machine | allowed + forbidden transitions, evaluation order, scoring, invariants documented | manual review of `verdict-state-machine.md` | pass |
| Smoke regression | frozen docs did not change code: diff between `v0.0.1` tag and `main` touches only `docs/` and `README.md` | `git diff --stat v0.0.1 v0.1.0` | pass |

### Reviewer manual test plan (docs-only)
1. Read `docs/00-requirements.md` and confirm D1–D5 match the intended product rules.
2. Pick any endpoint in `docs/api/endpoints.md` and find its row in the access matrix.
3. Pick any table in `docs/architecture/er.md` and find the story that needs it.
4. Walk a submission in `docs/architecture/verdict-state-machine.md` from `PENDING` to a verdict.

## API changes

No endpoints added. `docs/api/endpoints.md` sketches all endpoints for v1.

## Schema changes

None executed. `docs/architecture/er.md` is now the authoritative v1 domain model to be
migrated in M3.

## Diagrams updated

- `docs/architecture/er.md` — draft → v1 (columns, constraints, delete rules).
- `docs/architecture/verdict-state-machine.md` — new.
- `context.md`, `containers.md` — unchanged (still accurate for the current system).

## Decisions recorded

- ADR-0004 — domain model and scoring rules for v1 (D1–D5).
- Product rules D1–D5 also live in `docs/00-requirements.md` §4.

## Recap

### What I built

Nothing executable. A complete, frozen specification for v1: requirements, data model,
state machine, access rules and endpoint list.

### What I learned

- Freezing forces decisions that are easy to postpone in code — and postponed decisions are
  the ones that cause rewrites.
- A "small" feature like partial scoring touches the data model (`test_cases.points`),
  the state machine (stop at first failure), and the API contract at once.
- Writing the access matrix first revealed that `/api/problems` means different things to
  students and faculty, which led to the separate `/api/faculty/...` paths.

### What I would do differently

- Decide D1–D5 at the end of M0 rather than carrying them as open questions into M1.
