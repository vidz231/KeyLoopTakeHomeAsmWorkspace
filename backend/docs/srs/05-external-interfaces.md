# 05 - External Interfaces

## REST API

The service exposes JSON REST endpoints under `/api/v1`. Full endpoint contracts, dashboard support endpoints, request examples, response envelopes, errors, and cURL examples are documented in [REST API contract](../api/rest-contract.md).

## Authentication Interface

Local calls use:

```text
Authorization: Bearer user:<uuid>
```

The UUID must match an active `app_users.id` row. Role and dealership scope are loaded from the database.

## Client Interface

The implemented client interface is the React + Vite dashboard in `frontend/`. It uses relative `/api` service calls, local Vite proxying, bearer user tokens, and `X-Request-Id` headers. The backend can also be verified with cURL or OpenAPI through Springdoc outside production.

## Persistence Interface

The API persists CRM data to PostgreSQL. Schema creation and seed data are managed with Flyway migrations under `src/main/resources/db/migration`.

## Observability Interface

Requests accept or generate `X-Request-Id`, store it in MDC as `traceId`, and echo it in responses. Error payloads include `requestId` for correlation.
