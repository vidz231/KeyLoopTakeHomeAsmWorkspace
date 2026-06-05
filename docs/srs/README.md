# Software Requirements Specification

This SRS describes the Keyloop Scenario C Sales Lead Management Tool. It is backed by the implemented Spring Boot API, React/Vite dashboard, PostgreSQL/Flyway CRM schema, Redis realtime delivery, RBAC rules, request tracing, optional Datadog telemetry, and executable tests.

## Contents

| Section | Purpose |
|---|---|
| [01 - Introduction](01-introduction.md) | Purpose, audience, scope, and references. |
| [02 - Overall Description](02-overall-description.md) | Product perspective, actors, constraints, assumptions, and operating model. |
| [03 - Functional Requirements](03-functional-requirements.md) | Requirement IDs for lead inbox, detail, follow-up activity, assignment, lead creation, status management, auth, admin staff creation, persistent notifications, and closure requests. |
| [04 - Use Cases](04-use-cases.md) | Actor/use-case diagram plus use-case descriptions with preconditions and postconditions. |
| [05 - External Interfaces](05-external-interfaces.md) | REST, auth, local client, and persistence interfaces. |
| [06 - Data Requirements](06-data-requirements.md) | Data model references and schema expectations. |
| [07 - Non-Functional Requirements](07-non-functional-requirements.md) | Security, observability, maintainability, schema validation, and local operability. |
| [08 - Appendices](08-appendices.md) | AI collaboration, verification, and demo outline. |
