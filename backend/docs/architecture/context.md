# Context Diagram

```mermaid
flowchart LR
    Website["Dealership Website"] --> React["React + Vite Lead Dashboard"]
    Sales["Salesperson"] --> React
    Manager["Manager"] --> React
    React --> Api["Spring Boot Lead Management API"]
    Reviewer["Reviewer / API Client"] --> Api
    Api --> Db["PostgreSQL"]
    Api --> Obs["Logs / Metrics / Traces"]
```
