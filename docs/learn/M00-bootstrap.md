# M0 — Bootstrap: making three processes talk

This note assumes you know what a variable, a class and a database table are, but you have
never wired a browser to a server to a database. Read it before running anything.

---

## 0. What you should be able to explain afterwards

1. What a client and a server are, and which one is which here.
2. The anatomy of an HTTP request and a response.
3. Why the frontend runs on port 5173 and the API on 8080, and how they reach each other.
4. What the "layers" of the backend are *for*.
5. What dependency injection means in one sentence, without jargon.
6. Why we run PostgreSQL in a container.
7. Why M0 has no users, problems or tables — and why that is not laziness.

---

## 1. The mental model: a restaurant

| Restaurant | CodeEvalX |
|---|---|
| Dining room, menu, waiter | The React app in your browser |
| Kitchen | The Spring Boot API |
| Pantry / fridge | PostgreSQL |
| An order slip | An HTTP request |
| The plate that comes back | An HTTP response |

The customer never walks into the kitchen. The waiter never cooks. The kitchen never talks
to the customer directly. Each part has one job, and the order slip is the only thing they
share. That separation is the entire architecture of a web application.

---

## 2. What actually happens when you open `http://localhost:5173`

Follow the arrows. Every box is a real, separate process.

```
1  Browser  ──HTTP GET /───────────────►  Vite dev server (:5173)
2  Browser  ◄──index.html + main.tsx─────
3  Browser   executes React, renders the page
4  React    ──fetch('/api/health')──────►  Vite dev server
5  Vite     ──proxy─────────────────────►  Spring Boot API (:8080)
6  Spring   ──DispatcherServlet routes──►  HealthController.health()
7  Controller ──calls───────────────────►  DatabaseHealthService.status()
8  Service  ──JDBC "SELECT 1"──────────►  PostgreSQL (:5432)
9  Postgres ──result────────────────────►  Service       → "UP"
10 Service  ──"UP"─────────────────────►  Controller
11 Controller ──Jackson serialises──────►  {"api":"UP", ...}
12 JSON travels back down the same chain to the browser
13 React renders ✅ API and ✅ Database
```

Numbers 1–3 happen once. Numbers 4–13 happen every 5 seconds, because `HealthPanel`
polls. That is why you can stop the database and watch the page turn red on its own.

---

## 3. Concepts, one at a time

### 3.1 Client and server

A **client** asks. A **server** answers. "Server" is not a special computer — it is a
program that waits for requests on a port. Your laptop runs three servers at once:
Vite (5173), Spring Boot (8080) and PostgreSQL (5432).

### 3.2 HTTP in one table

An HTTP message has four parts:

| Part | Example | Meaning |
|---|---|---|
| Method | `GET` | What to do. `GET` reads, `POST` creates, `PUT` replaces, `DELETE` removes. |
| Path | `/api/health` | Which resource. |
| Headers | `Accept: application/json` | Metadata: what format I want, who I am, how to cache. |
| Body | *(empty for GET)* | The payload. Present on `POST`/`PUT`. |

The response adds a **status code**:

- `2xx` success (`200 OK`, `201 Created`)
- `4xx` *you* made a mistake (`400` bad input, `401` not logged in, `403` not allowed,
  `404` not found)
- `5xx` *the server* made a mistake (`500`)

Learning to read status codes is half of debugging a web app.

### 3.3 JSON

The lingua franca between languages. Java objects become JSON on the way out, TypeScript
objects come from JSON on the way in.

```json
{ "api": "UP", "database": "UP", "version": "0.0.1" }
```

On the Java side this is a `record`; on the TypeScript side an `interface`. They are two
descriptions of the same shape. If one changes and the other doesn't, you get a bug the
compiler cannot see — which is why `frontend/src/api/health.ts` has a comment telling you
to keep them in sync.

### 3.4 Ports

One machine, many services. A port is the street number on the building. `localhost` means
"this machine".

| Port | Service | Why |
|---|---|---|
| 5173 | Vite dev server | Serves the SPA and proxies `/api` |
| 8080 | Spring Boot | Common non-privileged HTTP port |
| 5432 | PostgreSQL | The database's standard port |

Ports below 1024 need admin rights, which is why development servers rarely use port 80.

### 3.5 Same-origin, and what the proxy buys us

A browser considers `http://localhost:5173` and `http://localhost:8080` **different
origins** (port differs). By default, JavaScript may not call a different origin; the
server must explicitly allow it with CORS headers.

We avoid the whole topic during development with a **proxy**:

```ts
// frontend/vite.config.ts
proxy: { '/api': { target: 'http://localhost:8080' } }
```

The browser calls `localhost:5173/api/health` — same origin, no CORS. Vite forwards it to
`:8080` on the server side, where CORS does not apply. In production we will do the same
thing with a reverse proxy, so the frontend never needs a hard-coded backend URL.

### 3.6 Spring Boot: beans and dependency injection

A **bean** is an object that Spring creates and manages for you. You mark a class
`@Service`, `@RestController` or `@Repository`, and Spring instantiates it at startup.

**Dependency injection** means you *declare what you need* in a constructor, and Spring
hands it to you:

```java
public HealthController(DatabaseHealthService databaseHealthService) { ... }
```

You never write `new DatabaseHealthService()`. Why is that good?

- The class does not need to know how its collaborator is built.
- In a test you pass a fake instead (see `HealthControllerTest`).
- Changing the implementation does not require editing every caller.

### 3.7 Layers, and what belongs where

```
HTTP  ──►  Controller  ──►  Service  ──►  Repository/JdbcTemplate  ──►  DB
           (translate)      (rules)        (SQL)
```

| Layer | Allowed to know about | Never does |
|---|---|---|
| Controller | HTTP: paths, status codes, request/response shapes | SQL, business rules |
| Service | The domain: rules, decisions | HTTP, JSON |
| Repository | SQL, the database | Rules, HTTP |

Why bother in a 40-line app? Because in a 40,000-line app, a controller that also writes
SQL becomes impossible to test and impossible to change. The habit is cheap now and
expensive later.

> `DatabaseHealthService` checks the connection — that is a rule about when we consider the
> database "usable", so it belongs in the service, not the controller.

### 3.8 Configuration and environment variables

Hard-coded values break when they change. Configuration comes from outside:

```yaml
url: ${DB_URL:jdbc:postgresql://localhost:5432/codeevalx}
```

Read it as: "use the `DB_URL` environment variable; if it is not set, use this default."
Same jar, different behaviour on your laptop, in CI, or in production. `.env.example`
documents every knob; `.env` (git-ignored) holds your values.

### 3.9 Docker and why the database lives in one

A container is a small, isolated Linux environment with everything a service needs. You
declare it in `docker-compose.yml`, and one command gives everyone on the team the *same*
PostgreSQL version with the *same* configuration.

Without containers you get "it works on my machine" — because it isn't the same machine.

`docker compose up -d` starts it in the background; `-d` means detached.

### 3.10 The vertical slice

The most important idea in this milestone.

You could build the whole database layer, then the whole API, then the whole UI, and only
at the end discover they don't fit together. Instead you build **one thin path through
every layer** on day one:

```
one screen → one endpoint → one query → one database
```

Once that path works, every future feature is "copy the path and add logic" instead of
"discover an integration problem". M0 is deliberately trivial in scope so the *shape* is
correct before anything is at stake.

---

## 4. File-by-file map

### Root

| File | Why it exists |
|---|---|
| `README.md` | The 30-second explanation and how to run it |
| `AGENTS.md` | Rules for humans and AI so the codebase stays consistent |
| `docker-compose.yml` | Local PostgreSQL, defined as code |
| `.env.example` | Documents every configuration variable |

### Backend (`backend/src/main/java/com/codeevalx/`)

| File | Role |
|---|---|
| `CodeEvalXApplication.java` | `main` method; starts Spring |
| `health/HealthController.java` | Maps `GET /api/health` to a method |
| `health/HealthResponse.java` | The JSON shape: `record` → serialised by Jackson |
| `health/DatabaseHealthService.java` | Runs `SELECT 1`, decides UP/DOWN |
| `resources/application.yml` | Config: port, datasource, actuator, logging |
| `test/.../HealthControllerTest.java` | Proves the HTTP contract with a mocked service |
| `test/.../DatabaseHealthServiceTest.java` | Proves UP/DOWN logic with a mocked JDBC |
| `test/.../CodeEvalXApplicationTests.java` | Proves the whole context starts |

### Frontend (`frontend/src/`)

| File | Role |
|---|---|
| `main.tsx` | Mounts React into `<div id="root">` |
| `App.tsx` | Page shell; composes features |
| `api/client.ts` | The single HTTP boundary: base URL, errors, JSON parsing |
| `api/health.ts` | Typed wrapper for the health endpoint |
| `features/health/HealthPanel.tsx` | Loading / ok / error states, polling, rendering |
| `index.css` | Global styles (Tailwind arrives at M6) |

Note the shape: `api/` knows *how* to talk to the server, `features/` knows *what* to show.
Nothing in `features/` calls `fetch`.

---

## 5. Guided tour

Run these in order and predict the output before pressing Enter.

```bash
docker compose up -d --wait db     # Postgres, health-checked
cd backend && ./mvnw test          # 5 tests, no database needed
cd backend && ./mvnw spring-boot:run

# in another terminal
curl -i localhost:8080/api/health
```

Read the response line by line: status line, headers, blank line, body.

```bash
cd frontend && npm run dev
```

Open <http://localhost:5173>. Then open the browser devtools → Network → refresh → click
`health`. You will see the request go to `localhost:5173/api/health`, not `8080`. That is
the proxy at work.

---

## 6. Break it on purpose

Understanding comes from seeing failure modes.

| Experiment | What you should observe | Lesson |
|---|---|---|
| `docker compose stop db`, wait 5 s | Page shows API ✅, Database ⛔. API did not crash. | "Service down" is a state, not an exception |
| Rename `database` to `db` in `HealthResponse` | Page shows `undefined`, not a crash | The JSON contract is implicit; types don't cross the wire |
| Change the API port to 8081 but not the proxy target | Red "Cannot reach the API" | Two configs must agree |
| Remove `@RestController` from the controller | 404 | Annotations are configuration |
| Delete `@Service` from the service | App fails to start: no bean found | DI is enforced at startup, not at runtime |
| Stop the API, keep the UI | Friendly error, no white screen | Error states are a feature |

Restart whatever you stopped afterwards.

---

## 7. Exercises

**E1 (easy).** Add `"database": "UNKNOWN"` as the response when the health service is
called before the pool is ready. Which layer should decide this?

**E2 (medium).** Add `GET /api/health/liveness` that returns `{"status":"UP"}` without
touching the database. What is the difference between *liveness* and *readiness*, and why
does Kubernetes care?

**E3 (medium).** Make the panel show *when* it last checked successfully ("2 seconds ago").
Where does that state live — server or client? Why?

**E4 (harder).** The frontend polls every 5 s. Change it to exponential backoff when the
API is down (5 s, 10 s, 20 s, max 60 s). What problem does backoff solve that a fixed
interval does not?

**E5 (written).** In two sentences: why does `HealthController` return HTTP 200 even when
the database is DOWN, while `/actuator/health` returns 503? Which is right for a human
dashboard, and which for a load balancer?

---

## 8. Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| `docker: cannot connect to the Docker daemon` | Docker Desktop not running | Open Docker Desktop, wait for "Running" |
| `Connection to localhost:5432 refused` | Database container not started | `docker compose up -d db` |
| `Port 8080 was already in use` | Another process owns the port | `lsof -i :8080`, stop it, or set `SERVER_PORT` |
| `Cannot reach the API` in the browser | API not running, or port mismatch | Check `curl localhost:8080/api/health` |
| `npm run dev` fails on Node version | Node too old | Node 20+ (22 recommended) |
| `./mvnw: Permission denied` | Wrapper not executable | `chmod +x mvnw` |
| Tests fail with `@SpringBootConfiguration not found` | Test class is outside the app package | Keep tests under `com.codeevalx` |
| Everything green but the page is stale | Browser cache / HMR missed the change | Hard refresh |

---

## 9. Self-check

You are ready for M1 if you can answer these without notes:

1. Which process serves `index.html`, and which one serves `/api/health`?
2. What is the difference between a 404 and a 500?
3. Why doesn't the frontend need a backend URL in development?
4. What does `@Service` actually change?
5. Why does a `record` become JSON with no extra code?
6. Why is `SELECT 1` enough to call the database healthy?
7. What would break first if we deleted `.env.example`?

---

## 10. What we deliberately did *not* build

No users, no login, no tables, no ORM, no Flyway, no Tailwind, no state library.
Every one of those is a milestone of its own, and adding them now would hide the thing M0
is meant to teach: **a request can travel all the way from a click to a database row and
back, and you can see every step.**
