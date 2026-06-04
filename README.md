# Keyloop Lead Management Workspace

This repository is a full-stack workspace for the Keyloop Scenario C sales lead management tool.

## Layout

| Folder | Purpose |
|---|---|
| `docs/` | Root system design package with SRS, C4 architecture diagrams, API contract, data model, RBAC, and testing evidence. |
| `backend/` | Spring Boot 3.5 API, PostgreSQL persistence, Flyway migrations, RBAC, request tracing, and backend tests. |
| `frontend/` | React + Vite + TypeScript dashboard built with shadcn/ui components and service-based API access. |

## Local Run

Start backend infrastructure and API:

```bash
cd backend
./gradlew startTestEnvironment
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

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

System design documentation starts at [docs/README.md](docs/README.md), including the C4 architecture diagrams, SRS, API contract, data model, RBAC, and testing evidence.
