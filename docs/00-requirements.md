# CodeEvalX — Requirements

Status: **DRAFT** — will be frozen at the end of milestone M1.
Owner: project maintainer.
Change process: once frozen, new ideas go to `docs/backlog.md` and are considered for a
future milestone.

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
| **Admin** | Keep the platform healthy and safe | No control over users, quotas, or runaway submissions |

## 4. Scope

### In scope for v1
- Three roles: `STUDENT`, `FACULTY`, `ADMIN`.
- Problems authored by faculty, with public and hidden test cases.
- Students submit **Java** source; the platform compiles and evaluates it asynchronously.
- Verdicts: accepted, wrong answer, compile error, runtime error, time limit, memory limit,
  internal error.
- AI review per submission: summary, time/space complexity, quality score, actionable feedback.
- Faculty: batches, assignment of problems to batches, per-student and per-problem analytics.
- Student: submission history and per-problem progress.

### Out of scope for v1 (see `docs/backlog.md`)
- Plagiarism / similarity detection.
- Languages other than Java.
- Live contests, leaderboards, ratings.
- OAuth / social login, email notifications.
- Horizontal scaling, Kafka, Kubernetes.

## 5. User stories

Format: *As a … I want … so that …* — each with acceptance criteria.

### US-1 Register and sign in
As a student I want an account so that my submissions are saved to me.
- [ ] Register with name, email, password; email must be unique.
- [ ] Passwords stored as a salted hash, never in plain text.
- [ ] Sign in returns a token; the SPA can call protected endpoints with it.
- [ ] A student cannot reach faculty endpoints.

### US-2 Browse problems
As a student I want to see available problems so that I can practise.
- [ ] List shows title, difficulty and whether I have already solved it.
- [ ] Problem view shows statement, constraints and sample cases only.
- [ ] Hidden test cases are never sent to the browser.

### US-3 Submit a solution
As a student I want to submit Java code and get a verdict.
- [ ] Submission is accepted instantly and marked `PENDING`.
- [ ] The code is compiled; a compile error is reported with the compiler message.
- [ ] Each test case is executed with a time and memory limit.
- [ ] The final verdict and per-test results appear without reloading the page.
- [ ] The student's source is never executed on the host without isolation.

### US-4 Understand the verdict
As a student I want an explanation, not just a red cross.
- [ ] Failed cases show input, expected and actual output (hidden cases show only the verdict).
- [ ] An AI review explains the likely cause and the complexity of my approach.
- [ ] Feedback is specific to my code, not generic advice.

### US-5 Author problems
As faculty I want to create problems with test cases so that I can assess my batch.
- [ ] Problem has title, statement, constraints, difficulty, limits and points.
- [ ] Test cases can be public (shown) or hidden.
- [ ] A problem cannot be published without at least one test case.

### US-6 Track a batch
As faculty I want a dashboard for my batch so that I know who needs help.
- [ ] See per-problem pass rates and per-student progress.
- [ ] Identify students below a threshold.
- [ ] Data is scoped to my batches only.

### US-7 Operate the platform
As admin I want to see system health and manage users.
- [ ] Health endpoint reports API and database status.
- [ ] Users can be deactivated.
- [ ] Abuse limits (submissions per minute) are configurable.

## 6. Non-functional requirements

| ID | Requirement | Target |
|---|---|---|
| NFR-1 | Submission → verdict latency (excluding AI) | p95 < 5 s for normal programs |
| NFR-2 | AI review latency | < 20 s, never blocks the verdict |
| NFR-3 | Isolation | No network, no host filesystem, CPU/memory/time capped |
| NFR-4 | Security | Passwords hashed, JWT signed, RBAC on every route |
| NFR-5 | Observability | Structured logs, request id, health endpoint, metrics |
| NFR-6 | Maintainability | One feature = one package; every endpoint tested |
| NFR-7 | Cost | AI calls cached by (problem, code hash) to avoid duplicate spend |

## 7. Success criteria

- A student can register, solve a problem end-to-end, and receive a review, unassisted.
- Faculty can create a batch, assign a problem, and read results without spreadsheets.
- The system survives a submission that loops forever or allocates unbounded memory.
- A new developer can understand the architecture from `docs/` alone.

## 8. Open questions

| # | Question | Needed by |
|---|---|---|
| Q1 | Do problems belong to a faculty member or to the platform? | M5 |
| Q2 | Is a submission scored per test case or all-or-nothing? | M7 |
| Q3 | Retention policy for source code and AI reviews? | M12 |
