# 02 - Overall Description

## Product Perspective

The Sales Lead Management Tool is a dealership-scoped CRM service. It accepts leads from a website integration, exposes lead work queues to salespeople and managers, records follow-up activity, maintains assignment history, tracks follow-up tasks, and routes salesperson closure requests to manager/admin review.

The backend owns authentication, authorization, persistence, validation, audit-friendly timeline behavior, Redis-backed realtime delivery, and persistent notifications. The implemented React + Vite dashboard consumes the REST API through email/password sessions, while cURL and OpenAPI support API verification.

## Actors

| Actor | Description |
|---|---|
| Website Integration | Creates website-originated leads through the lead creation API. |
| Salesperson | Works assigned leads, reads details, logs activities, schedules/completes follow-ups, and requests lead closure for manager review. |
| Manager | Sees dealership leads, assigns/reassigns work, logs activities, manually updates status, and reviews salesperson closure requests. |
| Admin | Has manager-level lead permissions and can create `SALES` and `MANAGER` staff accounts for the dealership. |

## Operating Environment

- Java 21 + Spring Boot 3.5.x.
- PostgreSQL with Flyway-managed schema migrations.
- Local development uses Docker Compose for PostgreSQL and Redis.
- The frontend runs with Vite on `http://localhost:5173` and proxies `/api` to the backend.
- Dashboard auth uses email/password login, HttpOnly session cookies, and CSRF protection.
- Local and test cURL auth can use bearer tokens in the shape `Authorization: Bearer user:<uuid>`.
- OpenAPI is available outside production through Springdoc.

## Technology Choices

| Choice | Reason |
|---|---|
| Java 21 + Spring Boot 3.5.x | Mirrors the reference backend, mature REST/security/data stack, and strong hiring-signal for enterprise services. |
| Gradle | Matches the reference repo conventions and supports concise CI commands. |
| PostgreSQL + Flyway | Persistent relational CRM data, schema versioning, and `ddl-auto=validate` discipline. |
| Redis | Pub/Sub transport and online-user presence store for lead event and notification SSE delivery. |
| Spring Data JPA | Fast implementation with explicit repositories and transaction boundaries. |
| Spring Security | Email/password login, session cookies, CSRF protection, RBAC, and non-prod local bearer support. |
| MapStruct | Compile-time mapper generation for application response mapping behind the `LeadResponseMapper` interface. |
| React + Vite | Implemented dashboard client with shadcn/ui components, TanStack Query, service wrappers, and local proxy support. |
| Docker Compose | Local PostgreSQL, Redis, and repeatable reviewer setup. |
| Docker multi-stage image | Builds a jar in one stage and runs it as a non-root user with a healthcheck. |
| Datadog | Optional full-stack observability through Browser RUM, Java APM, JSON logs, and the Docker Agent. |
| Springdoc OpenAPI | Reviewer-friendly API contract exploration outside production. |

## Architecture Boundary

The implementation follows dependency inversion across the main feature packages:

- `lead/api`: HTTP controllers, validation DTOs, response envelopes, and command mapping.
- `lead/application`: use-case interfaces, default implementations, application contracts, RBAC policy, and persistence ports.
- `lead/domain`: entities, enums, and domain behavior.
- `lead/infrastructure`: Spring Data repositories and JPA adapters that implement application ports.
- `shared`: cross-cutting logging, security, and error handling.

Application services do not import API or infrastructure classes. That rule is covered by `PackageBoundaryTest`.

## Assumptions And Dependencies

- Dealership is the tenant boundary for users, customers, vehicles, campaigns, leads, assignments, activities, follow-up tasks, closure requests, and notifications.
- Authentication resolves the user from the seeded `app_users` table; roles and dealership scope are database-backed.
- Reference data for the current submission is managed through Flyway seed data.
- Only true secrets belong in `.env`; non-secret defaults remain in tracked config, scripts, Docker Compose, or CI.
