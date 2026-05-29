# System Design

## Context Diagram

```mermaid
flowchart LR
    Website["Dealership Website"] --> React["ReactJS Lead UI / Demo Client"]
    Sales["Salesperson"] --> React
    Manager["Manager"] --> React
    React --> Api["Spring Boot Lead Management API"]
    Api --> Db["PostgreSQL"]
    Api --> Obs["Logs / Metrics / Traces"]
```

## High-Level Architecture

```mermaid
flowchart TB
    Client["ReactJS client or cURL test harness"] --> Security["Spring Security + RequestLoggingFilter"]
    Security --> Controller["lead/api controllers"]
    Controller --> Service["lead/application use-case interfaces"]
    Service --> Ports["lead/application port interfaces"]
    Service --> Domain["lead/domain entities and policies"]
    Ports --> Adapters["lead/infrastructure JPA adapters"]
    Adapters --> Repo["Spring Data repositories"]
    Repo --> Postgres["PostgreSQL + Flyway"]
    Security --> Error["GlobalExceptionHandler + ApiError"]
    Service --> Logs["metadata-only service logs with X-Request-Id"]
```

## Main Flow Sequence

```mermaid
sequenceDiagram
    actor User as Salesperson or Manager
    participant UI as ReactJS client
    participant API as Spring Boot API
    participant Auth as Security + RBAC
    participant Service as LeadService
    participant DB as PostgreSQL

    User->>UI: Open lead detail and add activity
    UI->>API: GET /api/v1/leads/{id} with Authorization + X-Request-Id
    API->>Auth: Authenticate and authorize dealership/assignment access
    Auth->>Service: loadLeadDetail(user, leadId)
    Service->>DB: Read lead, customer, vehicle, source, campaign, assignment, activities
    DB-->>Service: Lead aggregate
    Service-->>API: LeadDetailResponse
    API-->>UI: ApiEnvelope<LeadDetailResponse>

    UI->>API: POST /api/v1/leads/{id}/activities
    API->>Auth: Check activity:create permission
    Auth->>Service: logActivity(user, leadId, request)
    Service->>DB: Insert lead_activity and touch lead updated_at
    DB-->>Service: Activity
    API-->>UI: ApiEnvelope<LeadActivityResponse>
```

## Implementation Workflow

```mermaid
flowchart TD
    Empty["Previous behavior: empty repo, no application"]:::modified
    Removed["Removed logic: none"]:::removed
    Docs["Add documentation artifacts"]:::added
    Spring["Add Spring Boot backend"]:::added
    Schema["Add Flyway CRM schema"]:::added
    API["Add lead REST API"]:::added
    Tests["Add unit and integration tests"]:::added

    Empty --> Docs --> Spring --> Schema --> API --> Tests
    Removed -. no-op .-> Docs

    classDef removed fill:#ffd6d6,stroke:#b42318,color:#7a271a
    classDef added fill:#dff7df,stroke:#027a48,color:#054f31
    classDef modified fill:#fff3cd,stroke:#b54708,color:#7a2e0e
```

## Component Roles

| Component | Role |
|---|---|
| ReactJS client or cURL harness | Demonstrates the lead inbox, lead detail, activity logging, and manager assignment flows. |
| Spring Security | Parses local bearer tokens and requires authentication for lead APIs. |
| RequestLoggingFilter | Generates or accepts `X-Request-Id`, stores it in MDC as `traceId`, logs request start/end, and echoes the header. |
| Lead controllers | Thin HTTP adapters for validation, routing, response envelopes, and mapping HTTP DTOs to application commands. |
| Application services | Own use cases, transactions, RBAC decisions, and service-level logs. They depend on interfaces only. |
| Application contracts | Command, query, and response records used between API and use-case services. |
| Application ports | Persistence-facing interfaces such as `LeadPort`, `AppUserPort`, and `LeadActivityPort`. |
| Domain model | Represents dealerships, users, customers, vehicles, campaigns, sources, leads, assignments, and activities. |
| Infrastructure adapters | Implement application ports by delegating to Spring Data JPA repositories. |
| JPA repositories | Framework-specific persistence details, kept outside application services. |
| PostgreSQL + Flyway | Stores durable data and versioned schema migrations. |

## Package Boundaries

The implementation follows dependency inversion:

- `lead/api` may depend on application interfaces/contracts and domain enum values for HTTP binding.
- `lead/application` may depend on domain and application-owned ports/contracts.
- `lead/application` uses MapStruct through the `LeadResponseMapper` interface; generated mapper code remains behind that contract.
- `lead/application` must not import `lead/api` or `lead/infrastructure`.
- `lead/infrastructure` depends inward on application ports and domain entities to provide adapters.
- `lead/domain` stays free of Spring, API, and persistence adapter concerns.

This boundary is enforced by `PackageBoundaryTest`, which fails when application code imports API or infrastructure packages.

## Technology Choices

| Choice | Reason |
|---|---|
| Java 21 + Spring Boot 3.5.x | Mirrors the reference backend, mature REST/security/data stack, and strong hiring-signal for enterprise services. |
| Gradle | Matches the reference repo conventions and supports concise CI commands. |
| PostgreSQL + Flyway | Persistent relational CRM data, schema versioning, and `ddl-auto=validate` discipline. |
| Spring Data JPA | Fast implementation with explicit repositories and transaction boundaries. |
| Spring Security | RBAC, local dev bearer support, and a clean future JWT resource-server path. |
| MapStruct | Compile-time mapper generation for application response mapping behind the `LeadResponseMapper` interface. |
| ReactJS | Chosen client technology for the designed UI/demo surface; backend remains the fully implemented service layer. |
| Docker Compose | Local PostgreSQL and repeatable reviewer setup. |
| Docker multi-stage image | Builds a jar in one stage and runs it as a non-root user with a healthcheck. |
| Springdoc OpenAPI | Reviewer-friendly API contract exploration outside production. |

## Logging And Trace Strategy

- Use `X-Request-Id`; generate one if absent, store it in MDC as `traceId`, and echo it in every response.
- Console log pattern includes `[CID:%X{traceId}]`.
- Request logs use metadata-only `wide_event phase=start/end` events with method, path, sanitized query, status, duration, service, environment, and request id.
- Service logs use metadata-only start/end/error events in the lead services. They log IDs, status values, counts, and durations only.
- PII and secrets are not logged: email, phone, inquiry messages, activity notes, bearer tokens, and cookies are redacted or omitted.
- Error responses use `ApiError` and include `requestId` so logs and client errors can be correlated.
- Actuator exposes `health` and `info`.

## AI Collaboration

GenAI was used to evaluate scenario viability, produce a strict implementation plan, draft diagrams and API contracts, and help implement tests. The generated output was constrained by the assessment, the reference backend conventions, and executable verification. The final implementation was validated through tests and build commands rather than accepted directly from generated code.
