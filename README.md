# Keyloop Lead Management Workspace

This repository is a full-stack workspace for the Keyloop Scenario C sales lead management tool.

## Layout

| Folder | Purpose |
|---|---|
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

## Demo Personas

Local authentication uses `Authorization: Bearer user:<uuid>`.

| Persona | UUID | Role |
|---|---|---|
| Alice Sales | `20000000-0000-0000-0000-000000000001` | `SALES` |
| Bob Sales | `20000000-0000-0000-0000-000000000002` | `SALES` |
| Mia Manager | `20000000-0000-0000-0000-000000000003` | `MANAGER` |
| Andy Admin | `20000000-0000-0000-0000-000000000004` | `ADMIN` |
| Website Integration | `20000000-0000-0000-0000-000000000006` | `WEBSITE_INTEGRATION` |

Backend-specific architecture and API documentation remain under `backend/docs`.
