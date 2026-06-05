# Keyloop Scenario C - Sales Lead Management Tool

This folder implements **Scenario C: The Sales Lead Management Tool** from the Keyloop technical assessment. The backend is a Spring Boot API with PostgreSQL persistence, Redis-backed realtime delivery, Flyway migrations, RBAC, request tracing, Datadog-ready observability, and tests for the core lead-management flows. The workspace root also includes a React + Vite dashboard client in `../frontend`.

## What It Builds

- Lead inbox for salespeople and managers.
- Lead detail view with customer, vehicle, campaign/source attribution, assignment, and chronological activity history.
- Follow-up activity logging, follow-up task scheduling/completion, and automatic `NEW` to `CONTACTED` status progression for customer-contact activity.
- Manager-only lead assignment/reassignment.
- Manager/admin manual status updates with timeline audit rows.
- Salesperson closure requests with manager/admin approval or rejection.
- Persistent lead notifications and Redis-backed Server-Sent Events for realtime dashboard refresh.
- Dashboard support endpoints for the React client: current user, reference data, scoped summary counts, lead events, and notification streams.
- Full CRM-oriented data model with dealerships, users, customers, vehicles, campaigns, sources, leads, assignments, activities, follow-up tasks, closure requests, and notifications.

## Architecture Boundary

The code follows dependency inversion across the main feature packages:

- `lead/api`: HTTP controllers, validation DTOs, response envelopes, and command mapping.
- `lead/application`: use-case interfaces, default implementations, application contracts, RBAC policy, and persistence ports.
- `lead/domain`: entities, enums, and domain behavior.
- `lead/infrastructure`: Spring Data repositories and JPA adapters that implement application ports.
- `shared`: cross-cutting logging, security, and error handling.

Application services do not import API or infrastructure classes. That rule is covered by `PackageBoundaryTest`.

## Documentation

- [Documentation index](../docs/README.md)
- [Software requirements specification](../docs/srs/README.md)
- [Use cases](../docs/srs/04-use-cases.md)
- [Architecture diagrams](../docs/architecture/high-level-architecture.md)
- [Data dictionary](../docs/data/data-dictionary.md)
- [REST API contract](../docs/api/rest-contract.md)

## Technology Choices

| Technology | Reason |
|---|---|
| Java 21 + Spring Boot 3.5.x | Mature enterprise REST stack, strong typing, security, validation, persistence, and operational support. |
| Gradle | Fast build automation and parity with the reference backend conventions. |
| PostgreSQL + Flyway | Durable relational data, explicit schema versioning, and production-safe migrations. |
| Redis | Required Pub/Sub and online-user presence store for lead event and notification SSE delivery. |
| Spring Data JPA | Fast repository implementation with transaction boundaries and testable service interfaces. |
| Spring Security | Email/password login, HttpOnly session cookies, CSRF protection, local bearer compatibility, and service-level RBAC checks. |
| MapStruct | Compile-time mapper generation for application response mapping without hand-written boilerplate. |
| React + Vite | Implemented dashboard client in `../frontend`, using shadcn/ui components and service-based API access. |
| Docker Compose | Repeatable local PostgreSQL and Redis setup. |
| Datadog | Optional full-stack observability through Browser RUM, Java APM, JSON logs, and unified service tags loaded from the workspace root `.env`. |
| Springdoc OpenAPI | Reviewer-friendly API exploration outside production. |

## Build, Run, And Test

Start PostgreSQL and Redis:

```bash
./gradlew startTestEnvironment
```

Run the backend:

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

Run PostgreSQL, Redis, and the Datadog Agent from the shared workspace `.env`:

```bash
docker compose --profile observability up -d
DD_AGENT_HOST=localhost SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

The Agent reads `DD_API_KEY` and `DD_SITE` from `../.env`. Keep `DD_SITE` aligned with the Datadog account for the API key, for example `us5.datadoghq.com` for a US5 account. The backend also imports the root env through Spring config, but `DD_API_KEY` is only for the Agent and must not be exposed to the frontend.

When the backend runs with `dd-java-agent`, JSON logs include the existing `request_id` plus agent-injected `dd.trace_id`, `dd.span_id`, `dd.service`, `dd.env`, and `dd.version`. Do not statically add those `dd.*` fields in Spring logging config; the Java agent owns them for Docker/APM log correlation.

### Datadog Docker Smoke

Use this smoke when validating the observability profile with a real Datadog account. It checks the secret without printing it, starts PostgreSQL, Redis, and the Datadog Agent, runs the API image with the Java agent, and verifies that health and trace-header requests still work.

```bash
set -a && source ../.env && set +a
test -n "$DD_API_KEY" && test -n "$DD_SITE"
curl -sS -H "DD-API-KEY: $DD_API_KEY" "https://api.${DD_SITE}/api/v1/validate"

docker compose --profile observability up -d postgres redis datadog-agent
docker build -t keyloop-lead-management-api:datadog-smoke .
docker run -d --name keyloop-api-datadog-smoke \
  --network backend_default \
  --env-file ../.env \
  -e SPRING_PROFILES_ACTIVE=local \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/keyloop \
  -e SPRING_DATASOURCE_USERNAME=keyloop \
  -e SPRING_DATASOURCE_PASSWORD=keyloop \
  -e SPRING_DATA_REDIS_HOST=redis \
  -e SPRING_DATA_REDIS_PORT=6379 \
  -e DD_AGENT_HOST=datadog-agent \
  -e DD_TRACE_AGENT_PORT=8126 \
  -e DD_TRACE_ENABLED=true \
  -e DD_TRACE_STARTUP_LOGS=true \
  -e DD_LOGS_INJECTION=true \
  -p 8081:8080 \
  keyloop-lead-management-api:datadog-smoke

curl -sS http://localhost:8081/actuator/health
curl -sS \
  -H "Authorization: Bearer user:20000000-0000-0000-0000-000000000001" \
  -H "X-Request-Id: datadog-smoke-1" \
  -H "x-datadog-trace-id: 123456789" \
  -H "x-datadog-parent-id: 987654321" \
  http://localhost:8081/api/v1/leads
docker exec datadog-agent agent status
docker logs keyloop-api-datadog-smoke

docker rm -f keyloop-api-datadog-smoke
docker compose --profile observability rm -sf datadog-agent
```

Run tests:

```bash
./gradlew test
```

Build the jar and Docker image:

```bash
./gradlew bootJar
docker build .
```

Stop PostgreSQL and Redis:

```bash
./gradlew stopTestEnvironment
```

## Authentication

The React dashboard signs in with email/password and receives an HttpOnly session cookie. Mutating dashboard requests send a CSRF token from `GET /api/v1/auth/csrf`.

Seeded staff users share the demo password `KeyloopDemo!2026`:

| Persona | Email | UUID | Role |
|---|---|---|---|
| Alice Sales | `alice.sales@example.com` | `20000000-0000-0000-0000-000000000001` | `SALES` |
| Bob Sales | `bob.sales@example.com` | `20000000-0000-0000-0000-000000000002` | `SALES` |
| Mia Manager | `mia.manager@example.com` | `20000000-0000-0000-0000-000000000003` | `MANAGER` |
| Andy Admin | `andy.admin@example.com` | `20000000-0000-0000-0000-000000000004` | `ADMIN` |
| Eve Other Dealer | `eve.sales@example.com` | `20000000-0000-0000-0000-000000000005` | `SALES` |

Admin-only account creation is available at `POST /api/v1/users` for `SALES` and `MANAGER` users in the admin's dealership. The website integration user remains available for local bearer lead-ingestion demos but cannot log in with email/password.

Local and test profiles also support the local bearer token shape for cURL demos:

```text
Authorization: Bearer user:<uuid>
```

That local bearer path is disabled when the `prod` profile is active.

## Example Calls

```bash
curl -H 'Authorization: Bearer user:20000000-0000-0000-0000-000000000001' \
  -H 'X-Request-Id: demo-inbox-1' \
  'http://localhost:8080/api/v1/leads'
```

```bash
curl -H 'Authorization: Bearer user:20000000-0000-0000-0000-000000000001' \
  -H 'X-Request-Id: demo-detail-1' \
  'http://localhost:8080/api/v1/leads/70000000-0000-0000-0000-000000000001'
```

```bash
curl -X POST \
  -H 'Authorization: Bearer user:20000000-0000-0000-0000-000000000001' \
  -H 'Content-Type: application/json' \
  -H 'X-Request-Id: demo-activity-1' \
  -d '{"type":"CALL","summary":"Called customer","notes":"Customer asked about availability.","occurredAt":"2026-05-29T09:00:00Z","nextFollowUpAt":"2026-05-30T09:00:00Z"}' \
  'http://localhost:8080/api/v1/leads/70000000-0000-0000-0000-000000000001/activities'
```

## AI Collaboration Narrative

I used GenAI as a planning and implementation collaborator, not as an unchecked code generator. The workflow was:

1. Read the assessment and selected Scenario C because it offers the best 7-day balance of business value, technical depth, and implementation risk.
2. Directed the AI to produce a documentation-first plan with explicit user stories, Given/When/Then acceptance criteria, Mermaid diagrams, ERD, RBAC table, API contract, and test names.
3. Used the reference Spring backend to align infrastructure, Docker, Flyway, logging, request IDs, and package boundaries.
4. Verified the generated implementation through backend unit/integration tests, frontend unit/e2e tests, Flyway-backed PostgreSQL schema checks, and build commands.
5. Refined the implementation to keep controllers thin, business logic in service interfaces, infrastructure behind ports, and Redis/SSE or persistence details outside the application use cases.

Quality ownership remained with the engineer: every AI-generated design decision was checked against the challenge requirements, the repository conventions, and executable tests.

## Video Submission Outline

1. Introduce the chosen Scenario C and why it was selected.
2. Walk through the context, architecture, sequence, and ERD diagrams.
3. Show the full-stack app running locally with the Spring API and React dashboard.
4. Demonstrate lead inbox, lead detail, activity logging, follow-up tasks, manager assignment, sales closure request, manager review, notifications, and realtime dashboard refresh.
5. Explain the AI collaboration and verification strategy.
