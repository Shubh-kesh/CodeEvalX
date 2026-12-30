# M1 — Requirements: deciding what to build before building it

M1 writes no code. It turns a vague idea of a product into a contract precise enough that
a test can prove whether the code obeys it. Read this before reading `docs/00-requirements.md`.

---

## 0. What you should be able to explain afterwards

1. The difference between a wish and a requirement.
2. What a user story and an acceptance criterion are for.
3. How to turn a story into tables, columns and relationships.
4. Why some nouns become tables and others become columns.
5. What a state machine is and why "status" needs one.
6. Authentication vs authorisation, and why `404` can be a security answer.
7. Why the API has `/api/problems` **and** `/api/faculty/problems`.
8. What "frozen" means, and where new ideas go.

---

## 1. Why this milestone exists

Imagine two developers building US-4 without agreeing first.

> **Developer A:** "Failed test cases show the expected and actual output."
> **Developer B:** "Of course. That's the point."
> **Two weeks later, a hidden test case is leaked to every student.**

Both read the same sentence. Only one version of it is safe. Requirements exist to force
that disagreement to happen on paper, in five minutes, instead of in production, in an
incident review.

A **requirement** is a statement that can be proven true or false by running something.

| Wish (not a requirement) | Requirement |
|---|---|
| "Students should get helpful feedback." | "Failed public cases show input, expected output and actual output. Failed hidden cases show only the verdict." |
| "The app must be fast." | "p95 submission → verdict latency is under 5 s for normal programs." |
| "Secure login." | "Passwords are stored as a BCrypt hash; without a valid token a protected endpoint returns 401." |
| "Nice faculty dashboard." | "Per-problem pass rate and per-student progress are shown for each batch." |

If you cannot imagine the test or the click that proves it, it is a wish, not a requirement.

---

## 2. User stories

A user story names the **who**, the **what** and the **why** in one sentence:

```
As a  <role>  I want  <capability>  so that  <benefit>.
```

`US-3: As a student I want to submit Java code and get a verdict.`

The story is the headline. The real contract is the **acceptance criteria** — the checklist
under it. Each line must be checkable by a test or by clicking through the app.

Look at how US-4 was rewritten from the M0 draft:

| M0 draft (vague) | M1 freeze (testable) |
|---|---|
| "Failed cases show input, expected and actual output." | "Failed **public** cases show input, expected output and actual output." |
| — | "Failed **hidden** cases show only the verdict, never the input, expected or actual output." |

One word — *hidden* — changed the design of the API response, the `test_cases` table
(`hidden` column) and a whole test suite. That is what freezing is for.

**Good acceptance criteria are:**
- short and concrete
- about observable behaviour, not implementation ("returns 404", not "uses a HashMap")
- independently checkable

---

## 3. From words to tables

### Step 1 — Mark the nouns and verbs

Take US-3:

> *A **student** submits **Java code** for a **problem** and gets a **verdict** after the
> **test cases** are **evaluated**.*

Nouns: student, code, problem, verdict, test case.
Verbs: submits, evaluated.

### Step 2 — Noun → table, column, or computed?

A noun becomes its **own table** when it has its own identity and life cycle. Otherwise it
is a **column** on something else, or something **computed**.

| Noun | Decision | Why |
|---|---|---|
| student | table `users` | has identity, logs in, owns things |
| problem | table `problems` | has identity, many attributes, is authored |
| test case | table `test_cases` | a problem has **many** of them; each has its own data |
| submission | table `submissions` | one moment of one student solving one problem; immutable history |
| verdict | column `submissions.status` (+ rows in `submission_results`) | a submission has exactly one final verdict but **many** per-test verdicts |
| Java code | column `submissions.source_code` | belongs to exactly one submission |
| "solved" progress | **computed** | derived from submissions — never stored, or it goes stale |

> Rule of thumb: **"one of it" → column. "many of them" → table. "derived from others" → compute.**

### Step 3 — Verbs → relationships and cardinality

Cardinality asks "how many of each side?".

- one student makes **many** submissions · one submission belongs to **one** student → **1 : N**
- one problem has **many** test cases · one test case belongs to **one** problem → **1 : N**
- one batch has **many** students and one student can be in **many** batches → **M : N**

An M:N relationship needs a **join table**:

```
users (student) ──< batch_members >── batches
```

`batch_members` has one row per (batch, student) pair. The pair itself is the primary key:
`PRIMARY KEY (batch_id, student_id)`. That single line enforces "a student cannot be added
to the same batch twice" — the database, not the code, makes it impossible.

### Step 4 — Constraints encode rules

Rules can live in three places. Put each rule in the **strongest place that can hold it**:

| Place | Example | Strength |
|---|---|---|
| Database constraint | `email` unique, `status IN (...)` | Can never be bypassed |
| Service rule | "problem needs ≥1 test case before assigning" | Needs logic or multiple rows |
| Document only | "team uses tabs not spaces" | Advisory |

"One test case per (submission, test case)" → `UNIQUE (submission_id, test_case_id)` → the
database guarantees it. "A problem with submissions cannot be deleted" needs to look at
another table → service rule returning `409`.

---

## 4. State machines: the life of a submission

A status column with free-text values is a bug farm. "What if status goes from `AC` back to
`RUNNING`?" The state machine answers that **before** the code is written:

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> RUNNING
    RUNNING --> AC
    RUNNING --> WA
    RUNNING --> CE
    RUNNING --> RE
    RUNNING --> TLE
    RUNNING --> MLE
    RUNNING --> IE
```

Four ideas do all the work:

1. **States** — the legal values.
2. **Transitions** — the legal arrows. Anything not drawn is forbidden.
3. **Terminal states** — once entered, nothing leaves them. This is why "a verdict cannot
   change after it is final" is a one-line check instead of a convention.
4. **Invariants** — true at every moment. Example: "only one worker can move a submission
   from `PENDING` to `RUNNING`". In M9 this becomes one SQL statement:
   `UPDATE submissions SET status='RUNNING' WHERE id=? AND status='PENDING'`.

### Why stop at the first failure?

D2 says: evaluation stops at the first non-`AC` case. Couldn't we run every case and give a
more complete picture? Yes — but then a submission that times out on case 1 would still run
cases 2..50, wasting seconds of sandbox time per submission. The frozen rule trades
"complete per-case report" for "cheap and deterministic". That is a **design trade-off**,
written down so nobody is surprised later.

### A second, independent machine

The AI review has its own tiny state machine (`PENDING → READY | FAILED`) and **cannot**
change the verdict. Two machines instead of one means a slow or broken AI provider can
never corrupt the grading result.

---

## 5. Roles, ownership and access control

- **Authentication** = *who are you?* (login, token)
- **Authorisation** = *what may you do?* (the access matrix)

The access matrix is a table: **role × action → allow/deny**. If it is not in the table,
it is denied. That is safer than starting from "allow everything" and blocking exceptions.

Two principles worth memorising:

1. **The server checks. Always.** The UI hiding a button is convenience. Anyone can call
   `curl` with a valid student token. Every request re-checks ownership on the server.
2. **Return `404`, not `403`, for resources you may not know exist.** If student A requests
   student B's submission and gets `403`, they just learned "submission 42 exists". If they
   get `404`, they learned nothing. Use `403` only when the caller can already see the
   resource.

And one hole closed by design (D5): **registration always creates a `STUDENT`**. If
`POST /api/auth/register` accepted a `role` field, anyone could register as faculty.
Faculty accounts are seeded, not self-service.

---

## 6. The API sketch

Before deciding what fields a JSON body has, write down **what resources exist**:

| Method | Path | Who | Meaning |
|---|---|---|---|
| `POST` | `/api/submissions` | student | create a submission (a new resource) |
| `GET` | `/api/submissions/{id}` | owner / faculty | read that resource |
| `GET` | `/api/faculty/batches/{id}/analytics` | batch owner | read a computed view |

Why does the same noun have two paths?

- `GET /api/problems` (student) → *problems assigned to me*, public cases only
- `GET /api/faculty/problems` (faculty) → *problems I authored*, hidden cases included

They return different things for different people. Two paths keep the rule visible and
stop one handler from having to behave differently per role. `GET /api/submissions/{id}`
is deliberately shared because both roles read the same resource, scoped by ownership.

Notice also what is **not** there: no `PATCH`, no admin routes, no live-update socket.
Leaving things out on purpose is part of the design.

---

## 7. The freeze

When M1 ends:

- `docs/00-requirements.md` says **FROZEN v1**
- D1–D5 are recorded **with reasons** and ADR-0004 holds the technical rationale
- any new idea goes to `docs/backlog.md` — not into the current milestone
- changing a frozen rule needs a line in the Change Log

Why? Because a milestone that keeps accepting "one small feature" never ends. A backlog is
not a place ideas go to die; it is how you finish something.

---

## 8. Worked example: trace one action through all four artifacts

**Situation:** a student submits code for a problem.

| Artifact | What it says |
|---|---|
| **Requirement** (US-3) | Submission stored as `PENDING`, returned immediately; evaluated asynchronously |
| **Data model** (`er.md`) | Insert into `submissions` (student, problem, source, language `JAVA`, status `PENDING`). Requires `batch_members` + `assignments` to prove the problem is assigned to this student |
| **State machine** | `PENDING → RUNNING → AC/WA/CE/RE/TLE/MLE` — only these arrows exist; `AC` requires every case to pass |
| **API sketch** | `POST /api/submissions`, role `STUDENT`, returns `201` |
| **Access matrix** | Student ✅ on assigned problems only; faculty ⛔ |

Five documents, one sentence each. When M7 implements this, every line of code points back
to one of these rows.

---

## 9. Exercises

**E1.** Rewrite this wish as two testable requirements: *"Faculty should be able to manage
their batches easily."*

**E2.** Look at US-6: a faculty member removes a student from a batch. What should happen
to (a) the student's past submissions, (b) the student's ability to see the assigned
problems, (c) the faculty's analytics? Does the frozen spec answer all three? If not, that
is a **gap** — good reviewers find gaps before writing code.

**E3.** "Progress: `NOT_STARTED`, `ATTEMPTED`, `SOLVED`" is shown in US-2. Is it a column,
a table, or computed? Show the rule that derives it from `submissions`.

**E4.** Is a `problem` → `test_case` relationship 1:1, 1:N or M:N? What about `batch` ↔
`student`? Justify both from the user stories.

**E5.** Using the evaluation order in the state machine, give the verdict and score for:
- the program loops forever on test case 2 (points 10; case 1 passed, 20 points)
- the program prints `"42\n"` where expected is `"42"` (trailing whitespace is trimmed)
- compilation fails
- all 4 cases pass (points 10, 20, 30, 40)

**E6.** A faculty member from batch X requests `GET /api/submissions/{id}` for a submission
from batch Y. `404` or `403`? Why?

**E7.** Why is `PENDING → AC` forbidden by the invariants even though a very fast judge
could "know" the answer right away? Which invariant does it protect?

**E8.** The AI review returns invalid JSON. Walk through what happens to:
`ai_reviews.status`, `submissions.status`, `submissions.score`.

**E9 (design).** US-2 says a student cannot see hidden test cases. List **all** the
endpoints in `docs/api/endpoints.md` that could leak them, and the rule that protects each.

---

## 10. Self-check

1. What makes an acceptance criterion "testable"?
2. When does a noun become its own table instead of a column?
3. What is the primary key of `batch_members`, and what does it prevent?
4. Name the terminal states of a submission.
5. What is the difference between authentication and authorisation?
6. Why `/api/faculty/problems` instead of relying on role inside `/api/problems`?
7. What happens to a new idea discovered mid-milestone?
8. Which table answers "what did test case 7 return for submission 100"?

---

## 11. What we deliberately did *not* do

No migrations, no entities, no controllers, no screens. M2 starts the backend skeleton the
moment this contract is frozen. The only "deliverable" of M1 is a set of documents — and
the decisions inside them are what the next eleven milestones will be graded against.
