# Entity-Relationship Model (draft)

Status: **draft** — becomes authoritative at M3 with the first Flyway migration.
Column-level types are indicative; the migration is the source of truth.

```mermaid
erDiagram
    USER ||--o{ SUBMISSION : makes
    USER ||--o{ BATCH_MEMBER : "is member"
    USER ||--o{ BATCH : teaches

    BATCH ||--o{ BATCH_MEMBER : contains
    BATCH ||--o{ ASSIGNMENT : has
    ASSIGNMENT }o--|| PROBLEM : references

    PROBLEM ||--o{ TEST_CASE : has
    PROBLEM ||--o{ SUBMISSION : "receives"
    USER ||--o{ PROBLEM : authors

    SUBMISSION ||--o{ SUBMISSION_RESULT : "evaluated by"
    TEST_CASE ||--o{ SUBMISSION_RESULT : "compared with"
    SUBMISSION ||--o| AI_REVIEW : "reviewed by"

    USER {
        uuid id PK
        text email UK
        text password_hash
        text full_name
        text role "STUDENT|FACULTY|ADMIN"
        boolean active
        timestamptz created_at
    }

    BATCH {
        uuid id PK
        text name
        uuid faculty_id FK
    }

    BATCH_MEMBER {
        uuid batch_id FK
        uuid student_id FK
    }

    PROBLEM {
        uuid id PK
        text title
        text statement
        text difficulty "EASY|MEDIUM|HARD"
        int time_limit_ms
        int memory_limit_mb
        uuid created_by FK
    }

    TEST_CASE {
        uuid id PK
        uuid problem_id FK
        text input
        text expected_output
        boolean hidden
        int points
    }

    ASSIGNMENT {
        uuid id PK
        uuid batch_id FK
        uuid problem_id FK
        timestamptz due_at
    }

    SUBMISSION {
        uuid id PK
        uuid student_id FK
        uuid problem_id FK
        text language "JAVA"
        text source_code
        text status "PENDING|RUNNING|AC|WA|CE|RE|TLE|MLE|IE"
        int score
        timestamptz created_at
    }

    SUBMISSION_RESULT {
        uuid id PK
        uuid submission_id FK
        uuid test_case_id FK
        text verdict
        int runtime_ms
        int memory_kb
        text stderr
    }

    AI_REVIEW {
        uuid id PK
        uuid submission_id FK
        text summary
        text time_complexity
        text space_complexity
        int quality_score
        jsonb feedback
        text model
        timestamptz created_at
    }
```

## Notes

- `AI_REVIEW` is 1:0..1 with `SUBMISSION` — a review may fail; the verdict still stands.
- `SUBMISSION_RESULT` rows accumulate as test cases run, which makes "where did it fail"
  answerable per case rather than only in aggregate.
- All timestamps are `timestamptz`, stored in UTC.
