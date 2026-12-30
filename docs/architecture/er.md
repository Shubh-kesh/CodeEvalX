# Entity-Relationship Model v1 (frozen at M1)

Status: **FROZEN v1** — 2026-12-30
Becomes executable SQL in M3 (`backend/src/main/resources/db/migration`).
If the migration and this diagram disagree, fix one of them in the same PR.

## Conventions

- Table names are **plural** (`users`, `submissions`); entity names in Java will be singular.
- Primary keys: `id BIGINT GENERATED ALWAYS AS IDENTITY`.
- Enumerations are `VARCHAR` columns with a `CHECK` constraint. Simple to read; no PostgreSQL
  enum types (they are awkward to migrate).
- All timestamps are `TIMESTAMPTZ`, stored in UTC.
- All foreign keys are indexed.

## Diagram

```mermaid
erDiagram
    USERS ||--o{ BATCHES : "faculty owns"
    USERS ||--o{ BATCH_MEMBERS : "student joins"
    BATCHES ||--o{ BATCH_MEMBERS : contains
    BATCHES ||--o{ ASSIGNMENTS : has
    USERS ||--o{ PROBLEMS : authors
    PROBLEMS ||--o{ ASSIGNMENTS : "assigned via"
    PROBLEMS ||--o{ TEST_CASES : has
    USERS ||--o{ SUBMISSIONS : makes
    PROBLEMS ||--o{ SUBMISSIONS : receives
    SUBMISSIONS ||--o{ SUBMISSION_RESULTS : produces
    TEST_CASES ||--o{ SUBMISSION_RESULTS : "judged by"
    SUBMISSIONS ||--o| AI_REVIEWS : "reviewed by"

    USERS {
        bigint id PK
        varchar email UK "lower-cased"
        varchar password_hash "BCrypt"
        varchar full_name
        varchar role "STUDENT | FACULTY"
        boolean active
        timestamptz created_at
    }

    BATCHES {
        bigint id PK
        varchar name
        bigint faculty_id FK "USERS.id"
        timestamptz created_at
    }

    BATCH_MEMBERS {
        bigint batch_id PK,FK "BATCHES.id"
        bigint student_id PK,FK "USERS.id"
        timestamptz joined_at
    }

    PROBLEMS {
        bigint id PK
        bigint created_by FK "USERS.id"
        varchar title
        text statement
        text constraints
        varchar difficulty "EASY | MEDIUM | HARD"
        int time_limit_ms
        int memory_limit_mb
        timestamptz created_at
        timestamptz updated_at
    }

    TEST_CASES {
        bigint id PK
        bigint problem_id FK "PROBLEMS.id"
        text input
        text expected_output
        boolean hidden "false = public sample"
        int points
        int order_index
    }

    ASSIGNMENTS {
        bigint id PK
        bigint batch_id FK "BATCHES.id"
        bigint problem_id FK "PROBLEMS.id"
        timestamptz assigned_at
        timestamptz due_at "nullable"
    }

    SUBMISSIONS {
        bigint id PK
        bigint student_id FK "USERS.id"
        bigint problem_id FK "PROBLEMS.id"
        varchar language "JAVA"
        text source_code
        varchar status "see state machine"
        int score "0..total points"
        timestamptz created_at
        timestamptz started_at "nullable"
        timestamptz finished_at "nullable"
    }

    SUBMISSION_RESULTS {
        bigint id PK
        bigint submission_id FK "SUBMISSIONS.id"
        bigint test_case_id FK "TEST_CASES.id"
        varchar verdict "AC | WA | RE | TLE | MLE"
        int runtime_ms "nullable"
        int memory_kb "nullable"
        text output "nullable, truncated"
        text stderr "nullable, truncated"
    }

    AI_REVIEWS {
        bigint id PK
        bigint submission_id FK,UK "SUBMISSIONS.id"
        varchar status "PENDING | READY | FAILED"
        text summary "nullable"
        varchar time_complexity "nullable"
        varchar space_complexity "nullable"
        int quality_score "nullable, 0..100"
        jsonb feedback "nullable"
        varchar model "nullable"
        timestamptz created_at
        timestamptz completed_at "nullable"
    }
```

## Constraints that matter

| Table | Constraint | Why |
|---|---|---|
| `users` | `UNIQUE (lower(email))` | One account per person, case-insensitive |
| `users` | `role IN ('STUDENT','FACULTY')` | No role can be invented by a request |
| `batches` | `UNIQUE (faculty_id, name)` | No duplicate batch names per faculty |
| `batch_members` | `PRIMARY KEY (batch_id, student_id)` | Cannot add the same student twice |
| `test_cases` | `UNIQUE (problem_id, order_index)` | Evaluation order is deterministic |
| `assignments` | `UNIQUE (batch_id, problem_id)` | US-6: the same problem cannot be assigned twice |
| `submissions` | `language = 'JAVA'`, `status IN (...)` | Fixed language, valid states only |
| `submission_results` | `UNIQUE (submission_id, test_case_id)` | One result per case per submission |
| `submission_results` | `verdict IN ('AC','WA','RE','TLE','MLE')` | `CE` and `IE` are submission-level; no test ran |
| `ai_reviews` | `UNIQUE (submission_id)` | At most one review per submission (US-4) |
| `ai_reviews` | `quality_score BETWEEN 0 AND 100` | Score is comparable across models |

## Delete rules

Rules are enforced in the **service layer** (M5) with clear `409 Conflict` errors; FK
`ON DELETE CASCADE` is only used for child rows that make no sense without their parent.

| Deleting… | Rule |
|---|---|
| User | Not supported in v1 |
| Batch | Cascades `batch_members` and `assignments` |
| Problem | **Forbidden** if any `submissions` exist (`409`); otherwise cascades `test_cases` and `assignments` |
| Test case | Allowed only if never used in a `submission_results` row (`409` otherwise) |
| Submission | Not supported in v1 |

> Editing a test case's `expected_output` or `points` after submissions exist is allowed
> (the next submission uses the new values; past results keep the verdict they were given).

## How the stories map to the model

| Story | Tables it touches |
|---|---|
| US-1 Register / sign in | `users` |
| US-2 Assigned problems | `problems`, `test_cases`, `assignments`, `batches`, `batch_members`, `submissions` |
| US-3 Submit | `submissions`, `submission_results`, `test_cases` |
| US-4 Understand verdict | `submission_results`, `ai_reviews`, `test_cases` |
| US-5 Author problems | `problems`, `test_cases`, `users` |
| US-6 Track a batch | `batches`, `batch_members`, `assignments`, `submissions`, `submission_results` |

Every table is used by at least one story; every noun in the stories is a table or a
column (nothing is left implicit).
