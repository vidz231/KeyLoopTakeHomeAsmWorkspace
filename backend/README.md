# Keyloop Scenario C - Sales Lead Management Tool

This folder implements **Scenario C: The Sales Lead Management Tool** from the Keyloop technical assessment. The backend is a Spring Boot API with PostgreSQL persistence, Flyway migrations, RBAC, request tracing, Datadog-ready observability, and tests for the core lead-management flows. The workspace root also includes a React + Vite dashboard client in `../frontend`.

## What It Builds

- Lead inbox for salespeople and managers.
- Lead detail view with customer, vehicle, campaign/source attribution, assignment, and chronological activity history.
- Follow-up activity logging.
- Manager-only lead assignment/reassignment.
- Dashboard support endpoints for the React client: current user, reference data, and scoped summary counts.
- Full CRM-oriented data model with dealerships, users, customers, vehicles, campaigns, sources, leads, assignments, and activities.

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
| Spring Data JPA | Fast repository implementation with transaction boundaries and testable service interfaces. |
| Spring Security | Email/password login, HttpOnly session cookies, CSRF protection, local bearer compatibility, and service-level RBAC checks. |
| MapStruct | Compile-time mapper generation for application response mapping without hand-written boilerplate. |
| React + Vite | Implemented dashboard client in `../frontend`, using shadcn/ui components and service-based API access. |
| Docker Compose | Repeatable local PostgreSQL setup. |
| Datadog | Optional full-stack observability through Browser RUM, Java APM, JSON logs, and unified service tags loaded from the workspace root `.env`. |
| Springdoc OpenAPI | Reviewer-friendly API exploration outside production. |

## Build, Run, And Test

Start PostgreSQL:

```bash
./gradlew startTestEnvironment
```

Run the backend:

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

Run PostgreSQL and the Datadog Agent from the shared workspace `.env`:

```bash
docker compose --profile observability up -d
DD_AGENT_HOST=localhost SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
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

Stop PostgreSQL:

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
5. Refined the implementation to keep controllers thin, business logic in service interfaces, and infrastructure behind repositories.

Quality ownership remained with the engineer: every AI-generated design decision was checked against the challenge requirements, the repository conventions, and executable tests.

## Video Submission Outline

1. Introduce the chosen Scenario C and why it was selected.
2. Walk through the context, architecture, sequence, and ERD diagrams.
3. Show the full-stack app running locally with the Spring API and React dashboard.
4. Demonstrate lead inbox, lead detail, activity logging, manager assignment, and dashboard support data.
5. Explain the AI collaboration and verification strategy.
