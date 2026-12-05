# C4 Level 2 — Containers

A "container" is a separately runnable unit: a process, a server, a database.
**Solid = built as of M0. Dashed = planned, with the milestone that introduces it.**

```mermaid
flowchart TB
    subgraph browser["User's browser"]
        spa["React SPA<br/>Vite + TypeScript<br/>:5173"]
    end

    subgraph server["Application server"]
        api["CodeEvalX API<br/>Spring Boot 4 / Java 21<br/>:8080"]
        worker["Runner worker<br/>(M8–M9)"]
    end

    db[("PostgreSQL<br/>:5432")]
    queue{{"Job queue<br/>(M9)"}}
    sandbox["Docker sandbox<br/>(M8)"]
    llm["LLM API<br/>Groq (M10)"]

    spa -->|"HTTP/JSON<br/>REST"| api
    api -->|"JDBC"| db
    api -.->|"enqueue submission"| queue
    queue -.->|"dequeue"| worker
    worker -.->|"run untrusted code"| sandbox
    api -.->|"review request"| llm

    classDef planned stroke-dasharray: 5 5
    class worker,queue,sandbox,llm planned
```

## Containers as of M0

| Container | Technology | Responsibility | Port |
|---|---|---|---|
| Web SPA | React 19, TypeScript, Vite | UI, routing, talks only to the API | 5173 |
| API | Spring Boot 4, Java 21 | Auth, business rules, persistence, orchestration | 8080 |
| Database | PostgreSQL 16+ | Durable state | 5432 |

## Why the API is a modular monolith first

One process is easier to run, debug, deploy and reason about. Feature packages
(`health`, `problem`, `submission`, ...) keep boundaries honest inside it. When the runner is
extracted in M8, the boundary that already exists in code becomes a boundary in deployment —
which is precisely the lesson.

## Request path in M0

```
Browser  --GET /api/health-->  Vite dev server  --proxy-->  Spring Boot  --SELECT 1-->  PostgreSQL
                                                                  |
Browser  <-------- { api: "UP", database: "UP" } -----------------+
```
