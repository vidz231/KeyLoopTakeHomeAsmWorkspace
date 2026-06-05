# Keyloop Lead Management Workspace

This repository is a full-stack workspace for the Keyloop Scenario C sales lead management tool.

## Layout

| Folder | Purpose |
|---|---|
| `docs/` | Root system design package with SRS, C4 architecture diagrams, API contract, data model, RBAC, testing evidence, and observability strategy. |
| `backend/` | Spring Boot 3.5 API, PostgreSQL persistence, Redis-backed realtime delivery, Flyway migrations, RBAC, request tracing, Datadog-ready JSON logs/APM, and backend tests. |
| `frontend/` | React + Vite + TypeScript dashboard built with shadcn/ui components, realtime updates, notification inbox, Datadog RUM, and service-based API access. |

## Shared Environment

Copy `.env.example` to `.env` at the workspace root when Datadog telemetry is needed. The same root file is read by the backend, frontend Vite build, and Docker Compose.

- Keep `DD_API_KEY` only in `.env`; it is the Datadog Agent secret and must not be committed.
- Set non-secret Datadog defaults such as `DD_SITE`, `DD_ENV`, `DD_SERVICE`, and `DD_VERSION` in tracked config or `.env.example`; override them in the root `.env` only when the local account/runtime needs different values.
- `VITE_DATADOG_APPLICATION_ID` and `VITE_DATADOG_CLIENT_TOKEN` are browser-visible RUM configuration values, not backend secrets. They are loaded by Vite because they use the `VITE_` prefix.
- When Datadog values are absent, the backend and frontend still run locally and in CI with telemetry disabled.

## Local Run

Start backend infrastructure and API:

```bash
cd backend
./gradlew startTestEnvironment
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

To run the local Datadog Agent alongside PostgreSQL and Redis:

```bash
cd backend
docker compose --profile observability up -d
DD_AGENT_HOST=localhost SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

The Datadog Agent reads `DD_API_KEY` and `DD_SITE` from the workspace root `.env`. The Spring Boot logs keep `request_id`; when the app runs with `dd-java-agent`, the agent injects `dd.trace_id`, `dd.span_id`, `dd.service`, `dd.env`, and `dd.version` into JSON logs for log/trace correlation.

Start the frontend in another terminal:

```bash
cd frontend
npm install
npm run dev
```

The frontend runs on `http://localhost:5173` and proxies `/api` to `http://localhost:8080`.

## Verification

```bash
cd backend && ./gradlew test && docker build .
cd frontend && npm test -- --run && npm run build && npm run e2e
```

GitHub Actions runs the same backend Gradle/Docker checks and frontend npm unit, build, and Playwright checks for pull requests to `main`.

## Demo Accounts

The React dashboard uses email/password login with an HttpOnly session cookie and CSRF protection. Seeded staff users share the demo password `KeyloopDemo!2026`.

| Account | Email | Role |
|---|---|---|
| Alice Sales | `alice.sales@example.com` | `SALES` |
| Bob Sales | `bob.sales@example.com` | `SALES` |
| Mia Manager | `mia.manager@example.com` | `MANAGER` |
| Andy Admin | `andy.admin@example.com` | `ADMIN` |

Local and test profiles also keep the cURL-friendly `Authorization: Bearer user:<uuid>` convention for direct API demos. That local bearer path is disabled when the `prod` profile is active.

## Demo Flow

The current demo covers the full lead lifecycle:

1. Sign in as `Mia Manager` or `Andy Admin`.
2. Review the lead inbox, filters, summary counts, and persisted notification menu.
3. Assign or reassign a lead to a salesperson.
4. Sign in as a salesperson, open lead detail, log customer-contact activity, schedule or complete follow-up tasks, and request lead closure instead of manually patching status.
5. Sign back in as a manager/admin to approve or reject the closure request, observe status-change timeline evidence, and see Redis-backed realtime updates refresh the dashboard.

System design documentation starts at [docs/README.md](docs/README.md), including the C4 architecture diagrams, SRS, API contract, data model, RBAC, and testing evidence.
