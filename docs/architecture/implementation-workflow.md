# Implementation Workflow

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
