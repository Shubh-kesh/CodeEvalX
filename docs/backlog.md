# Backlog

Ideas that are **out of scope for the current milestone**. Nothing here is lost; nothing
here is allowed to sneak into a frozen milestone.

Format: `- **Idea** — why it might matter; target milestone (or "later").`

## Deferred from v1 requirements (M1 decisions)
- **Admin role and user management** — deferred by decision D3. The `users.role` column
  allows `ADMIN` later without a schema change. Needs: activate/deactivate users, reset
  passwords, configure rate limits. Target: M13+.
- **Self-service password reset / email verification** — requires an email provider. Later.
- **Faculty invitations / self-registration** — v1 seeds faculty accounts (decision D5).
  Later: an admin invites faculty by email.
- **Problem draft/publish state** — v1 treats a problem as usable once it has a test case.
  A draft/published workflow may matter once problems are shared across faculty. Later.

## Product
- Plagiarism / code similarity detection (AST normalisation + comparison) — M13+.
- Support Python and C++ submissions — M13+; requires a second toolchain in the sandbox.
- Live contests, leaderboards, ratings — later.
- Student-facing practice streaks and topic tags — later.
- Problem import/export (markdown + test bundle) — later.
- OAuth / Google sign-in — later.

## Engineering
- Redis cache for problem/test-case reads once read load matters — M11/M12.
- SSE → WebSocket if bidirectional collaboration is ever needed — later.
- Kafka/RabbitMQ if the DB-backed queue becomes a bottleneck — only after M9 measurements.
- Kubernetes manifests — only after container deployment is understood — M12+.
- Full-text search over problem statements — later.
- Multi-tenancy (multiple institutes) — later.

## Learning / docs
- Recorded walkthrough per milestone.
- "Explain this code" annotations for each file.
- A deliberately broken branch to practise debugging (`lab/break-it`).
