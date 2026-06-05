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
- NFR-020: Datadog telemetry shall be optional and disabled when required Datadog environment values are absent.
- NFR-021: The Datadog API key shall be loaded only from the workspace root `.env`; frontend code shall receive only browser-visible `VITE_DATADOG_*` RUM configuration values.
- NFR-022: The Docker Datadog Agent shall read `DD_API_KEY` and `DD_SITE` from the workspace root `.env` so the API key and Datadog site stay paired.

## Logging And Trace Strategy

- Use `X-Request-Id`; generate one if absent, store it in MDC as `traceId`, and echo it in every response.
- Console logs use Spring Boot structured `logstash` JSON. MDC includes `traceId` and `request_id`.
- Request logs use metadata-only `wide_event` JSON fields with method, path, sanitized query, status, duration, service, environment, version, and request id.
- Datadog Java Agent configuration uses unified service tags: `DD_SERVICE`, `DD_ENV`, and `DD_VERSION`.
- In Datadog-enabled runtime, `dd.trace_id`, `dd.span_id`, `dd.service`, `dd.env`, and `dd.version` are injected by `dd-java-agent`; Spring logging config must not statically add duplicate `dd.*` keys.
- Datadog Browser RUM captures dashboard views/resources/errors and injects first-party trace headers for `/api/**` calls when `VITE_DATADOG_APPLICATION_ID` and `VITE_DATADOG_CLIENT_TOKEN` are present.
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
