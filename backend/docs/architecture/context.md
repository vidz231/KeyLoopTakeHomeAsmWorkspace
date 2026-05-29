# Context Diagram

```mermaid
flowchart LR
    System(("Keyloop Lead Management System"))

    Salesperson["Salesperson"] -->|Lead Inbox| System
    Salesperson -->|Lead Detail| System
    Salesperson -->|Activity Timeline| System

    Manager["Manager"] -->|Lead Inbox| System
    Manager -->|Lead Assignment| System
    Manager -->|Lead Status| System

    Admin["Admin"] -->|Reference Data| System
    Admin -->|Lead Operations| System

    Website["Dealership Website"] -->|Website Lead| System
    Reviewer["Reviewer / API Client"] -->|API Contract| System
```
