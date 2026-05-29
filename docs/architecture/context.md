# Context Diagram

```mermaid
flowchart LR
    Website["Dealership Website"] --> React["ReactJS Lead UI / Demo Client"]
    Sales["Salesperson"] --> React
    Manager["Manager"] --> React
    React --> Api["Spring Boot Lead Management API"]
    Api --> Db["PostgreSQL"]
    Api --> Obs["Logs / Metrics / Traces"]
```
