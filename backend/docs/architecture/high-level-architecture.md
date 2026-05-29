# High-Level Architecture

```mermaid
flowchart TB
    Client["React + Vite dashboard"] --> Security["Spring Security session auth + CSRF + RequestLoggingFilter"]
    ApiTools["cURL / OpenAPI verification"] --> Security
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
| React + Vite dashboard | Implements email/password login, admin-only staff account creation, lead inbox, lead detail, activity logging, status updates, assignment, and summary flows. |
| cURL / OpenAPI verification | Exercises REST contracts directly outside the dashboard when reviewing or debugging API behavior. |
| Spring Security | Authenticates staff email/password sessions, enforces CSRF for session-backed writes, keeps non-prod local bearer compatibility, and requires authentication for lead APIs. |
| RequestLoggingFilter | Generates or accepts `X-Request-Id`, stores it in MDC as `traceId`, logs request start/end, and echoes the header. |
| Lead controllers | Thin HTTP adapters for validation, routing, response envelopes, and mapping HTTP DTOs to application commands. |
| Application services | Own use cases, transactions, RBAC decisions, and service-level logs. They depend on interfaces only. |
| Application contracts | Command, query, and response records used between API and use-case services. |
| Application ports | Persistence-facing interfaces such as `LeadPort`, `AppUserPort`, and `LeadActivityPort`. |
| Domain model | Represents dealerships, users, customers, vehicles, campaigns, sources, leads, assignments, and activities. |
| Infrastructure adapters | Implement application ports by delegating to Spring Data JPA repositories. |
| JPA repositories | Framework-specific persistence details, kept outside application services. |
| PostgreSQL + Flyway | Stores durable data and versioned schema migrations. |
