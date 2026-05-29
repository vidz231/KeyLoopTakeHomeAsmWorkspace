# Keyloop Leads Frontend

React + Vite + TypeScript dashboard for the Keyloop lead-management backend.

## Stack

- React 19
- Vite
- shadcn/ui source components
- TanStack Query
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
