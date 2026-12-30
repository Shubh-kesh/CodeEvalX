# ADR-0004 — Domain model and scoring rules for v1

- **Status:** Accepted
- **Date:** 2026-12-30
- **Milestone:** M1

## Context

M0 left three product questions open (problem visibility, scoring, admin role) and one
technical choice (ID type). M1 must freeze the domain model before any schema or code is
written, because every later milestone builds on it.

## Decision

1. **D1 — Visibility:** a student sees a problem only if it is assigned to a batch they
   belong to. Unassigned problems return `404` to students.
2. **D2 — Scoring:** each test case carries `points`. `score` is the sum of points of
   passed cases. Status is `AC` only when every case passes; otherwise the first failing
   case decides the status. Evaluation stops at the first non-`AC` case.
3. **D3 — Roles:** only `STUDENT` and `FACULTY` in v1. `ADMIN` is deferred.
4. **D4 — Primary keys:** `BIGINT GENERATED ALWAYS AS IDENTITY`.
5. **D5 — Faculty provisioning:** registration always creates a `STUDENT`; faculty accounts
   come from a seed script (M4). `test_cases.hidden` separates sample cases from hidden ones.
6. **Model shape:** nine tables — `users`, `batches`, `batch_members`, `problems`,
   `test_cases`, `assignments`, `submissions`, `submission_results`, `ai_reviews`.
   Enumerations are `VARCHAR + CHECK`. `submission_results` stores per-test outcomes; `CE`
   and `IE` are submission-level verdicts because no test case ran.

## Rationale

- **Assigned-only visibility** gives one access rule (`assignment → batch → membership`)
  and makes batches meaningful instead of decorative.
- **Partial scoring with stop-at-first-failure** rewards progress while keeping the verdict
  deterministic and the runner cheap: it cannot be tricked into running the remaining
  expensive tests after a failure.
- **Two roles** halves the auth surface. Since `role` is a column, adding `ADMIN` needs no
  migration.
- **Bigint IDs** are readable in logs, URLs and SQL lessons. Guessable IDs are acceptable
  for a classroom platform and ownership is still checked server-side.
- **No self-registered faculty** closes the simplest privilege-escalation hole before it
  exists.
- **Separate `ai_reviews` table** lets AI generation fail without touching the verdict.

## Consequences

- A problem can exist with zero test cases, but it cannot be assigned until it has at least
  one (service rule in M5).
- A problem with submissions cannot be deleted (`409`); a used test case cannot be deleted.
- Changing a test case after submissions exist affects only future submissions.
- Adding `ADMIN` later means: extend the CHECK constraint, add seed/admin UI — no table
  changes.

## Alternatives rejected

- Global problem library visible to all students — weaker batch semantics.
- All-or-nothing scoring — loses the partial-progress signal students value.
- UUID primary keys — noisier to read; no threat model here that needs unguessable IDs.
- Storing test results as a JSON column on `submissions` — unqueryable; analytics in M11
  needs rows.
