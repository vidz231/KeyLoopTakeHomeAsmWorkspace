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

## Architecture

- `src/lib`: shared API client and formatting helpers.
- `src/services`: backend service wrappers.
- `src/features/leads`: dashboard feature types, hooks, and components.
- `src/components/ui`: shadcn/ui generated source components.
- `src/components/layout`: dashboard shell and navigation.
