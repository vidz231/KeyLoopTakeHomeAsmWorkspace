# High-Level Architecture

```mermaid
C4Container
    title High-Level Architecture - Keyloop Lead Management System

    System_Ext(otherSystem, "Other System")

    Container_Boundary(keyloopSystem, "Keyloop Lead Management System") {
        Container(frontend, "ReactJS")
        Container(backend, "Spring Boot")
        ContainerDb(database, "PostgreSQL")
    }

    Rel(otherSystem, frontend, "Use app")
    Rel(frontend, backend, "Call API")
    Rel(backend, frontend, "Receive response")
    Rel(backend, database, "Query data")
    Rel(database, backend, "Return data")
```

## Component Roles

| Component | Role |
|---|---|
| ReactJS | Browser dashboard for lead workflows. |
| Spring Boot | REST API for business logic. |
| PostgreSQL | Persistent CRM data store. |
