# Verdict State Machine

Status: **FROZEN v1** — 2026-12-30 (M1)
Applies to `submissions.status` and `submissions.score`.
Referenced by US-3 and US-4. Implemented in M7 (naive runner) and M9 (queue).

## Why this exists

A submission is not just a row with fields — it is a thing that **moves through states**.
Writing the allowed moves down first means the code later only has one place to check:
"is this transition legal?" Bugs like "verdict changed after it was final" become impossible
to express.

## States

| State | Meaning | Terminal? |
|---|---|:---:|
| `PENDING` | Stored, nothing has run yet | no |
| `RUNNING` | A judge has picked it up and is compiling/running | no |
| `AC` | Accepted — every test case passed within limits | **yes** |
| `WA` | Wrong Answer — first failing case produced wrong output | **yes** |
| `CE` | Compile Error — compilation failed; no test case ran | **yes** |
| `RE` | Runtime Error — program crashed on a test case | **yes** |
| `TLE` | Time Limit Exceeded on a test case | **yes** |
| `MLE` | Memory Limit Exceeded on a test case | **yes** |
| `IE` | Internal Error — the judge failed, not the student | **yes** |

## Diagram

```mermaid
stateDiagram-v2
    [*] --> PENDING: student submits (API)
    PENDING --> RUNNING: judge claims the submission
    PENDING --> IE: judge cannot start (e.g. queue/storage failure)
    RUNNING --> CE: compilation failed
    RUNNING --> AC: all test cases passed
    RUNNING --> WA: output mismatch
    RUNNING --> RE: non-zero exit / exception
    RUNNING --> TLE: case exceeded time limit
    RUNNING --> MLE: case exceeded memory limit
    RUNNING --> IE: judge itself crashed
```

## Allowed transitions

| From | To | Trigger | Who performs it |
|---|---|---|---|
| – | `PENDING` | Submission created | API (M7) |
| `PENDING` | `RUNNING` | Worker claims the job **atomically** | Runner (M7/M9) |
| `PENDING` | `IE` | Job can never be started | Runner |
| `RUNNING` | `CE` | Compiler exits non-zero | Runner |
| `RUNNING` | `RE` | Program exits non-zero / throws | Runner |
| `RUNNING` | `TLE` | Wall-clock exceeds `time_limit_ms` | Runner |
| `RUNNING` | `MLE` | Memory exceeds `memory_limit_mb` | Runner |
| `RUNNING` | `WA` | Output differs from expected | Runner |
| `RUNNING` | `AC` | Every test case passed | Runner |
| `RUNNING` | `IE` | Runner failure, timeout of the judge itself | Runner |

Anything not in this table is **forbidden**.

## Evaluation order (frozen)

1. **Compile.** If compilation fails → status `CE`, compiler message saved, **no**
   `submission_results` rows, score `0`. Done.
2. **Run test cases** in ascending `order_index`.
3. For each case, apply checks in this order:
   - wall time > `time_limit_ms` → `TLE`
   - memory > `memory_limit_mb` → `MLE`
   - exit code ≠ 0 → `RE`
   - stdout (normalised line endings, trailing whitespace trimmed) ≠ expected output → `WA`
   - otherwise → `AC`
4. **Stop at the first non-AC case.** The submission's status is that case's verdict.
5. If every case is `AC`, the submission's status is `AC`.

## Scoring

- `score` = sum of `points` of the test cases that returned `AC` (including the public and
  hidden cases that ran before the stopping point).
- A fully correct submission scores the total points of all test cases.
- `CE` and `IE` always have `score = 0`.

## Invariants

These are the properties the tests in M7 must prove:

1. **Terminal means terminal.** No transition out of `AC`, `WA`, `CE`, `RE`, `TLE`, `MLE`, `IE`.
2. **No skipping.** `PENDING → AC` is illegal; a submission must pass through `RUNNING`.
3. **Only one worker.** The `PENDING → RUNNING` transition is atomic, so two workers can
   never evaluate the same submission.
4. **`RUNNING` always ends.** Every claimed submission must finish in a terminal state,
   even if the runner dies (the queue's visibility timeout returns it, or marks `IE`).
5. **Classic wrong answers stay wrong.** A terminal verdict is never recomputed, even if
   the problem's test cases are edited later. Re-submission is a new row.
6. **The source is never modified** after creation.

## AI review is a separate machine

The AI review runs after the verdict and **cannot** change it:

```mermaid
stateDiagram-v2
    [*] --> PENDING: submission reaches terminal state
    PENDING --> READY: model returned valid review
    PENDING --> FAILED: model error / invalid response / timeout
    READY --> [*]
    FAILED --> [*]
```

- Stored in `ai_reviews.status` (`PENDING | READY | FAILED`).
- One review per submission (`UNIQUE (submission_id)`).
- If it is `FAILED`, the submission verdict and score are untouched (US-4).
- A static-analysis fallback (complexity only) is a later enhancement, not v1.
