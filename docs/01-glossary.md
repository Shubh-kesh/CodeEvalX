# Glossary — Ubiquitous Language

Use these words consistently in code, docs and UI. When a term is ambiguous, fix this file.

| Term | Meaning |
|---|---|
| **Problem** | A programming task a student solves. Has a statement, constraints and test cases. |
| **Test case** | One input + expected output pair used to judge a submission. |
| **Hidden case** | A test case whose input/output is never shown to the student. |
| **Submission** | One student's source code for one problem, at one moment in time. |
| **Verdict** | The outcome of evaluating a submission. See below. |
| **Judge** | The component that compiles and runs a submission against test cases. |
| **Runner** | The isolated process/container that actually executes untrusted code. |
| **Batch** | A group of students taught by one faculty member. |
| **Assignment** | A problem attached to a batch with an optional due date. |
| **AI review** | Generated analysis of a submission: summary, complexity, quality, feedback. |
| **Adjudication** | Deciding the final verdict from per-test-case results. |

## Verdict values

| Verdict | Code | Meaning |
|---|---|---|
| Accepted | `AC` | All test cases passed within limits. |
| Wrong Answer | `WA` | Program produced incorrect output. |
| Compile Error | `CE` | Source did not compile. |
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
