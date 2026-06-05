# High-Level Architecture

```mermaid
C4Container
    title High-Level Architecture - Keyloop Lead Management System

    System_Ext(otherSystem, "Other System")
    System_Ext(datadog, "Datadog Platform")

    Container_Boundary(keyloopSystem, "Keyloop Lead Management System") {
        Container(frontend, "ReactJS + Datadog RUM")
        Container(backend, "Spring Boot + Datadog Java Agent")
        Container(agent, "Datadog Agent")
        ContainerDb(database, "PostgreSQL")
        Container(cache, "Redis")
    }

    Rel(otherSystem, frontend, "Use app")
    Rel(frontend, backend, "Call API with X-Request-Id and Datadog trace headers")
    Rel(backend, frontend, "Receive response with X-Request-Id")
    Rel(backend, database, "Query data")
    Rel(database, backend, "Return data")
    Rel(backend, cache, "Publish realtime events")
    Rel(cache, backend, "Deliver subscribed events")
    Rel(frontend, datadog, "Send RUM views, resources, and errors")
    Rel(backend, agent, "Emit traces, JVM metrics, and JSON logs")
    Rel(agent, datadog, "Forward APM, logs, and metrics")
```

## Component Roles

| Component | Role |
|---|---|
| ReactJS + Datadog RUM | Browser dashboard for lead workflows, frontend error tracking, resource telemetry, and first-party `/api/**` trace header injection when root `.env` values are present. |
| Spring Boot + Datadog Java Agent | REST API for business logic plus HTTP, JDBC, JVM, and error telemetry without changing controller or service call boundaries. |
| Datadog Agent | Uses `DD_API_KEY` and `DD_SITE` from the workspace root `.env` to forward APM, logs, and runtime telemetry to the matching Datadog site. |
| PostgreSQL | Persistent CRM data store. |
| Redis | Required realtime Pub/Sub and online-user presence store for lead event and notification SSE delivery. |

## Observability Workflow

```mermaid
flowchart LR
  Old["No platform forwarding\nprevious: console + Actuator only"]:::removed
  FE["React dashboard\nmodified: X-Request-Id plus Datadog RUM"]:::modified
  RUM["Datadog RUM\nnew: views, resources, errors, trace headers"]:::added
  API["Spring Boot API\nmodified: keeps request id, accepts trace headers"]:::modified
  JavaAgent["Datadog Java Agent\nnew: HTTP, JDBC, JVM traces/metrics"]:::added
  Logs["JSON logs\nmodified: redacted metadata + request_id + agent-injected dd fields"]:::modified
  Agent["Datadog Agent\nnew: ships APM/logs/metrics using root .env key and site"]:::added
  DD["Datadog platform\nnew: dashboards, APM, RUM, logs, alerts"]:::added

  Old -. replaced by .-> Agent
  FE --> RUM --> API
  API --> JavaAgent --> Agent --> DD
  API --> Logs --> Agent

  classDef removed fill:#ffd6d6,stroke:#b42318,color:#111;
  classDef added fill:#d1fadf,stroke:#067647,color:#111;
  classDef modified fill:#fef0c7,stroke:#b54708,color:#111;
```
