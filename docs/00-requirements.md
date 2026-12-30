# CodeEvalX — Requirements

Status: **FROZEN v1** — 2026-12-30 (milestone M1)
Owner: project maintainer
Change process: this document is frozen for v1. New ideas go to `docs/backlog.md`
and are considered for a later milestone. Changing a frozen requirement requires
a new entry in the Change Log at the bottom and a matching ADR if it is architectural.

---

## 1. Vision

CodeEvalX removes the manual work from coding assessment. A student writes a program in a
browser; the platform runs it in a sandbox against test cases, tells the student exactly
what went wrong, and then explains *why* — analysing complexity, style and correctness in
plain language. Faculty stop grading by hand and start reading trends.

## 2. Problem statement

Manual evaluation of coding assignments is slow, inconsistent between graders, and gives
the student nothing beyond a score. Existing online judges return `Wrong Answer` without
explanation, which teaches trial-and-error instead of reasoning.

## 3. Personas

| Persona | Goal | Pain today |
|---|---|---|
| **Student** | Know if my solution is correct *and* why it isn't | Opaque verdicts; no feedback until marks are published |
| **Faculty** | Assess a whole batch consistently | Manual checking, spreadsheets, no visibility into weak topics |

There is no Admin persona in v1 (see `docs/backlog.md`).

## 4. Decisions locked for v1

These were open questions at M0 and were decided at the start of M1. The rationale matters
more than the choice.

| # | Question | Decision | Why |
|---|---|---|---|
| D1 | Which problems can a student see? | Only problems **assigned to a batch** the student is a member of | One access rule: `assignment → batch → membership`. Simple to state, simple to test |
| D2 | How is a submission scored? | Each test case has **points**. Score = sum of passed cases. Verdict is `AC` only if all pass; otherwise the first failing case's verdict | Rewards partial progress and stays easy to compute and explain |
| D3 | Roles in v1? | `STUDENT` and `FACULTY` only | No user-management screens needed; the `role` column lets us add `ADMIN` later without a schema change |
| D4 | Entity IDs? | `BIGINT GENERATED ALWAYS AS IDENTITY` | Readable in URLs, logs and SQL lessons. Guessable IDs are acceptable for a classroom platform |
| D5 | How do faculty accounts exist? | Public registration **always** creates a `STUDENT`. Faculty accounts are provisioned by a seed script (M4) | A user must never be able to grant themselves a role |

## 5. Scope

### In scope for v1
- Two roles: `STUDENT`, `FACULTY`.
- Email + password registration and sign-in; role-based access control.
- Faculty author problems with public and hidden test cases, limited to their own account.
- Faculty create batches, add students, assign problems (optionally with a due date).
- Students see only problems assigned to their batches.
- Students submit **Java** source; it is compiled and evaluated asynchronously.
- Per-test verdicts and a final submission verdict (state machine in
  `docs/architecture/verdict-state-machine.md`).
- Partial scoring by test-case points.
- AI review per submission: summary, time/space complexity, quality score, feedback.
- Faculty analytics: per-batch, per-problem and per-student summaries.

### Out of scope for v1 (see `docs/backlog.md`)
- Admin role, user management, abuse controls UI.
- Plagiarism / similarity detection.
- Languages other than Java.
- Live contests, leaderboards, ratings.
- OAuth / social login, email notifications, password reset.
- Horizontal scaling, Kafka, Kubernetes.

## 6. User stories

Format: *As a … I want … so that …* — every acceptance criterion must be checkable by a
test or by clicking through the app.

### US-1 Register and sign in
As a **student** I want an account so that my submissions belong to me.
- [ ] Register with full name, email, password; email is stored lower-cased and unique.
- [ ] Registration always creates a `STUDENT`. No request field can change the role.
- [ ] Passwords are stored as a salted hash (BCrypt), never plain text.
- [ ] Sign-in with valid credentials returns a signed token; wrong credentials return `401`.
- [ ] Protected endpoints return `401` without a valid token and `403` for the wrong role.
- [ ] Faculty accounts are created only by the seed script, never by registration.

### US-2 Browse assigned problems
As a **student** I want to see the problems assigned to me so that I can practise.
- [ ] The list contains only problems assigned to a batch I am a member of.
- [ ] Each row shows title, difficulty and my progress (`NOT_STARTED`, `ATTEMPTED`, `SOLVED`).
- [ ] A problem view shows statement, constraints, time/memory limits and **public** sample cases.
- [ ] Hidden test cases are never included in any response to a student.
- [ ] Requesting a problem I am not assigned returns `404` (do not reveal that it exists).

### US-3 Submit a solution
As a **student** I want to submit Java code and get a verdict.
- [ ] A submission can target only a problem assigned to me; source language is fixed to `JAVA`.
- [ ] Source code larger than 64 KB is rejected with `400`.
- [ ] A valid submission is stored with status `PENDING` and returned immediately (`201`).
- [ ] Evaluation runs asynchronously; the student's request never waits for compilation or execution.
- [ ] The code is compiled first; a compile failure ends as `CE` with the compiler message.
- [ ] Each test case runs under the problem's time and memory limits.
- [ ] Status and score change only along the transitions allowed by the state machine.
- [ ] A terminal verdict is never overwritten; the student's source code is never modified.
- [ ] Per-test results and the final verdict become visible without reloading the page.

### US-4 Understand the verdict
As a **student** I want an explanation, not just a red cross.
- [ ] Failed **public** cases show input, expected output and actual output.
- [ ] Failed **hidden** cases show only the verdict, never the input, expected or actual output.
- [ ] `CE` shows the compiler diagnostic; `RE` shows the error output (truncated).
- [ ] An AI review gives a summary in plain language, time and space complexity, a quality
      score, and at least one concrete improvement for my code.
- [ ] The AI review is generated at most once per submission and appears asynchronously.
- [ ] If the AI review fails, the verdict and score are unaffected (review status `FAILED`).
- [ ] Only the submission's owner and faculty of the owning batch can read the review.

### US-5 Author problems
As **faculty** I want to create problems with test cases so that I can assess my batch.
- [ ] A problem has title, statement, constraints, difficulty (`EASY`/`MEDIUM`/`HARD`),
      time limit (ms) and memory limit (MB); defaults apply when omitted.
- [ ] A test case has input, expected output, a `hidden` flag, points and an evaluation order.
- [ ] Public test cases double as the sample cases shown to students.
- [ ] A problem without at least one test case cannot be assigned to a batch.
- [ ] Faculty can view and edit only problems they created; others return `404`.
- [ ] A problem that already has submissions cannot be deleted (`409`).

### US-6 Track a batch
As **faculty** I want a dashboard for my batch so that I know who needs help.
- [ ] Faculty can create batches; a batch has exactly one owning faculty member.
- [ ] Faculty can add or remove a student from their batch by email.
- [ ] Faculty can assign problems to their batch with an optional due date; the same
      problem cannot be assigned twice to the same batch.
- [ ] Faculty see submissions and AI reviews only for students in their own batches.
- [ ] Per-problem pass rate and per-student progress are shown for each batch.
- [ ] Students below a configurable pass threshold are highlighted.

## 7. Roles and permissions (access matrix)

If an action is not listed here, it is **denied**. Every row becomes a test in M4–M5.

| Action | Anonymous | Student | Faculty |
|---|:---:|:---:|:---:|
| Register / sign in | ✅ | – | – |
| Read own profile | ⛔ | ✅ own | ✅ own |
| List / view assigned problems (public cases only) | ⛔ | ✅ assigned only | – |
| List / view own authored problems (including hidden cases) | ⛔ | ⛔ | ✅ own only |
| Create / edit own problem | ⛔ | ⛔ | ✅ own only |
| Delete own problem (only if no submissions exist) | ⛔ | ⛔ | ✅ own only |
| Manage test cases of own problem | ⛔ | ⛔ | ✅ own only |
| List / view own batches (with members and assignments) | ⛔ | ⛔ | ✅ own only |
| Create / delete own batch | ⛔ | ⛔ | ✅ own only |
| Add / remove members of own batch | ⛔ | ⛔ | ✅ own batches only |
| Assign / un-assign a problem on own batch | ⛔ | ⛔ | ✅ own batches only |
| Submit a solution | ⛔ | ✅ assigned problems | ⛔ |
| List / view submissions + per-test results | ⛔ | ✅ own only | ✅ own batches only |
| View AI review | ⛔ | ✅ own only | ✅ own batches only |
| View batch analytics | ⛔ | ⛔ | ✅ own batches only |

Every endpoint in `docs/api/endpoints.md` maps to exactly one row above.

**Ownership is checked on the server**, never inferred from what the UI hides. A request
for someone else's resource returns `404` so the API does not leak that it exists.

## 8. Non-functional requirements

| ID | Requirement | Target |
|---|---|---|
| NFR-1 | Submission → verdict latency (excluding AI review) | p95 < 5 s for normal programs |
| NFR-2 | AI review latency | < 20 s, never blocks the verdict |
| NFR-3 | Isolation | No network, no host filesystem; CPU, memory and time capped |
| NFR-4 | Security | BCrypt passwords, signed tokens, RBAC on every route, parameterised SQL only |
| NFR-5 | Observability | Structured logs with a request id, health endpoint, metrics |
| NFR-6 | Maintainability | One feature = one package; every endpoint tested |
| NFR-7 | Cost | AI calls cached by `(problem, code hash)` to avoid duplicate spend |
| NFR-8 | Abuse limits | Submission rate per student is configurable (default enforced in M12) |

## 9. Success criteria

- A student can register, solve an assigned problem, and receive a review, unassisted.
- Faculty can create a batch, assign a problem, and read results without spreadsheets.
- The system survives a submission that loops forever or allocates unbounded memory.
- A new developer can understand the architecture from `docs/` alone.

## 10. Open questions

None. All questions from the M0 draft are resolved in section 4. New questions go to
`docs/backlog.md`.

## 11. Change log

| Date | Version | Change |
|---|---|---|
| 2026-12-06 | draft | Initial draft created at M0 |
| 2026-12-30 | v1 (frozen) | Resolved D1–D5; removed Admin persona; added access matrix; separated public/hidden feedback |
