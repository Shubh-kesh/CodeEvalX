# C4 Level 1 — System Context

Who uses CodeEvalX, and what it depends on. **M0 state**: only what exists today is drawn
solid; planned integration is dashed.

```mermaid
flowchart LR
    student[Student]
    faculty[Faculty]
    admin[Admin]

    codeevalx["CodeEvalX<br/><i>Coding assessment platform</i>"]

    student -->|"solves problems, reads reviews"| codeevalx
    faculty -->|"authors problems, reads analytics"| codeevalx
    admin -->|"operates the platform"| codeevalx

    codeevalx -.->|"code review + complexity<br/>(M10)"| llm["LLM provider<br/>(Groq, OpenAI-compatible API)"]
```

## Actors

| Actor | Interaction |
|---|---|
| Student | Registers, browses problems, submits Java, reads verdict + AI review |
| Faculty | Creates problems/tests, assigns to batches, reads dashboards |
| Admin | Manages users, watches health and quotas |

## External systems

| System | Status | Why |
|---|---|---|
| LLM provider (Groq) | Planned, M10 | AI review of submitted code |
| Docker engine | Planned, M8 | Sandbox for running student code |

Everything else — auth, storage, analytics — is internal to the platform.
