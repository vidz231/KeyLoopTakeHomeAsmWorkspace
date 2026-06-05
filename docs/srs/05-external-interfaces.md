# 05 - External Interfaces

## REST API

The service exposes JSON REST endpoints under `/api/v1` plus the `/api/v1/leads/events` Server-Sent Events stream for dashboard refresh notifications. Full endpoint contracts, dashboard support endpoints, realtime event shape, request examples, response envelopes, errors, and cURL examples are documented in [REST API contract](../api/rest-contract.md).

## Authentication Interface

The React dashboard authenticates with `POST /api/v1/auth/login`, stores the server-managed HttpOnly session cookie, and sends CSRF headers on mutating requests. `GET /api/v1/auth/csrf` returns the CSRF header name and token.

Local and test cURL calls can still use:

```text
Authorization: Bearer user:<uuid>
```

The UUID must match an active `app_users.id` row. Role and dealership scope are loaded from the database. The local bearer path is disabled under the `prod` profile.

## Client Interface

The implemented client interface is the React + Vite dashboard in `frontend/`. It uses relative `/api` service calls, local Vite proxying, session cookies, CSRF headers for writes, `X-Request-Id` headers for REST calls, and an authenticated EventSource connection to refresh lead table, detail, and summary state after committed lead changes. The backend can also be verified with cURL or OpenAPI through Springdoc outside production.

## Persistence Interface

The API persists CRM data to PostgreSQL. Schema creation and seed data are managed with Flyway migrations under `src/main/resources/db/migration`.

## Observability Interface

Requests accept or generate `X-Request-Id`, store it in MDC as `traceId` and `request_id`, and echo it in responses. Error payloads include `requestId` for correlation.

Datadog observability is optional and configured from the workspace root `.env`. The backend accepts Datadog RUM trace headers on CORS preflight requests, the Docker Compose Datadog Agent reads `DD_API_KEY` and `DD_SITE` from the root `.env`, and the React dashboard reads only browser-safe `VITE_DATADOG_*` values. `DD_API_KEY` is never bundled into frontend code.

When the backend runs with `dd-java-agent`, the agent provides HTTP, JDBC, JVM, and error telemetry and injects `dd.trace_id`, `dd.span_id`, `dd.service`, `dd.env`, and `dd.version` into JSON logs. The application keeps ownership of `X-Request-Id` and `request_id` so request-id correlation remains available even when Datadog is disabled.
