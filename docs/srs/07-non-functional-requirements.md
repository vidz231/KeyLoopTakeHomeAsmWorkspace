# 07 - Non-Functional Requirements

## Security And RBAC

- NFR-001: The system shall authenticate lead API requests before use-case services execute.
- NFR-002: The system shall load role and dealership scope from `app_users`.
- NFR-003: The system shall enforce salesperson assigned-lead scope and manager/admin dealership scope.
- NFR-004: Error responses for authorization failures shall include `requestId`.

## Observability

- NFR-005: The system shall accept or generate `X-Request-Id`.
- NFR-006: The system shall store the request id in MDC as `traceId`.
- NFR-007: The system shall log request start/end metadata with method, path, sanitized query, status, duration, service, environment, and request id.
- NFR-008: The system shall not log PII or secrets such as email, phone, inquiry messages, activity notes, bearer tokens, or cookies.
- NFR-009: Actuator shall expose `health` and `info`.

## Logging And Trace Strategy

- Use `X-Request-Id`; generate one if absent, store it in MDC as `traceId`, and echo it in every response.
- Console log pattern includes `[CID:%X{traceId}]`.
- Request logs use metadata-only `wide_event phase=start/end` events with method, path, sanitized query, status, duration, service, environment, and request id.
- Service logs use metadata-only start/end/error events in the lead services. They log IDs, status values, counts, and durations only.
- PII and secrets are not logged: email, phone, inquiry messages, activity notes, bearer tokens, and cookies are redacted or omitted.
- Error responses use `ApiError` and include `requestId` so logs and client errors can be correlated.
- Actuator exposes `health` and `info`.

## Maintainability

- NFR-010: Controllers shall depend on application service interfaces, not concrete implementations.
- NFR-011: Application services shall depend on application ports rather than Spring Data repositories.
- NFR-012: Application code shall not import API or infrastructure packages.
- NFR-013: Response mapping shall stay behind the `LeadResponseMapper` interface.

## Data Integrity

- NFR-014: PostgreSQL schema changes shall be versioned with Flyway.
- NFR-015: The database shall enforce enum-like values through check constraints.
- NFR-016: The database shall enforce at most one active assignment per lead.

## Local Operability

- NFR-017: Reviewers shall be able to start PostgreSQL through Docker Compose.
- NFR-018: Reviewers shall be able to run tests with `./gradlew test`.
- NFR-019: Reviewers shall be able to build the jar with `./gradlew bootJar`.
