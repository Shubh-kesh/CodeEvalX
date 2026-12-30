# Glossary — Ubiquitous Language

Use these words consistently in code, docs and UI. When a term is ambiguous, fix this file.

| Term | Meaning |
|---|---|
| **Problem** | A programming task a student solves. Has a statement, constraints and test cases. |
| **Test case** | One input + expected output pair used to judge a submission. |
| **Public case** | A test case with `hidden = false`. Shown to students as a sample; its input/expected/actual may be revealed on failure (US-4). |
| **Hidden case** | A test case with `hidden = true`. Its input and output are never shown to a student. |
| **Assigned problem** | A problem linked to a batch by an `assignment`. A student may see and submit only assigned problems. |
| **Submission** | One student's source code for one problem, at one moment in time. Immutable except `status`, `score` and `finished_at`. |
| **Verdict** | The outcome of evaluating a submission. See below. |
| **Partial score** | Sum of `points` of the test cases that passed. `AC` requires every test case to pass. |
| **Terminal state** | A status that can never change afterwards: `AC`, `WA`, `CE`, `RE`, `TLE`, `MLE`, `IE`. |
| **Judge** | The component that compiles and runs a submission against test cases. |
| **Runner** | The isolated process/container that actually executes untrusted code. |
| **Batch** | A group of students owned by one faculty member. |
| **Assignment** | A link between a batch and a problem, with an optional due date. Unique per (batch, problem). |
| **AI review** | Generated analysis of a submission: summary, complexity, quality, feedback. |
| **Ownership** | The rule that a user may act on a resource only if they own it directly or through a batch. Enforced on the server. |

## Verdict values

| Verdict | Code | Meaning |
|---|---|---|
| Accepted | `AC` | All test cases passed within limits. |
| Wrong Answer | `WA` | Program produced incorrect output. |
| Compile Error | `CE` | Source did not compile. No test case ran. |
| Runtime Error | `RE` | Program crashed (exception, non-zero exit). |
| Time Limit Exceeded | `TLE` | Program exceeded the time limit. |
| Memory Limit Exceeded | `MLE` | Program exceeded the memory limit. |
| Internal Error | `IE` | The judge itself failed. Never the student's fault. |
| Pending | `PENDING` | Accepted by the API, not yet evaluated. |
| Running | `RUNNING` | Currently being evaluated. |

## State machine

```
PENDING ──► RUNNING ──► AC | WA | CE | RE | TLE | MLE
                  └───► IE   (judge failure)
```

Full rules, including what order failures are checked in, live in
`docs/architecture/verdict-state-machine.md`.
