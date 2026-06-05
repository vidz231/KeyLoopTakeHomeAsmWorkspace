# Keyloop Leads Frontend

React + Vite + TypeScript dashboard for the Keyloop lead-management backend.

## Stack

- React 19
- Vite
- shadcn/ui source components
- TanStack Query
- Datadog Browser RUM
- Vitest + Testing Library
- Playwright

## Commands

```bash
npm install
npm run dev
npm test -- --run
npm run build
npm run e2e
```

The development server runs on `http://localhost:5173` and proxies `/api` to the backend at `http://localhost:8080`.

## Datadog RUM

The frontend reads Datadog settings from the workspace root `.env` through Vite's `envDir`. Only `VITE_DATADOG_*` values are available to browser code.

- Required to enable RUM: `VITE_DATADOG_APPLICATION_ID` and `VITE_DATADOG_CLIENT_TOKEN`.
- Optional defaults: `VITE_DATADOG_SITE=datadoghq.com`, `VITE_DATADOG_ENV=local`, `VITE_DATADOG_SERVICE=keyloop-leads-frontend`, `VITE_DATADOG_TRACE_SAMPLE_RATE=20`.
- Session Replay defaults to `0` so reviewer/demo sessions are not recorded unless deliberately enabled.
- API calls keep the existing `X-Request-Id` header while Datadog injects first-party trace headers for `/api/**`.

## Demo Login

Seeded staff users share the demo password `KeyloopDemo!2026`.

| Account | Email | Role |
|---|---|---|
| Mia Manager | `mia.manager@example.com` | `MANAGER` |
| Andy Admin | `andy.admin@example.com` | `ADMIN` |

Admins can create `SALES` and `MANAGER` staff accounts from the app header after signing in.

## Architecture

- `src/lib`: shared API client, CSRF handling, and formatting helpers.
- `src/services`: backend service wrappers for auth, reference data, and lead workflows.
- `src/features/auth`: login and admin account creation surfaces.
- `src/features/leads`: dashboard feature types, hooks, and components.
- `src/components/ui`: shadcn/ui generated source components.
- `src/components/layout`: dashboard shell and navigation.
