# Context Diagram

```mermaid
flowchart LR
    System(("Keyloop Lead Management System"))

    Salesperson["Salesperson"] -->|Lead Inbox| System
    Salesperson -->|Lead Detail| System
    Salesperson -->|Activity Timeline| System
    Salesperson -->|Closure Request| System
    Salesperson -->|Lead Notification| System

    Manager["Manager"] -->|Lead Inbox| System
    Manager -->|Lead Assignment| System
    Manager -->|Lead Status| System
    Manager -->|Closure Review| System
    Manager -->|Lead Notification| System

    Admin["Admin"] -->|Staff Account| System
    Admin -->|Reference Data| System
    Admin -->|Lead Operations| System
```
