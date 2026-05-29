# High-Level Architecture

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
