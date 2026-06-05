# Sequence Diagrams

## Email/Password Session Auth

```mermaid
flowchart LR
    Persona["Removed: visible persona selector sends Bearer user:<uuid>"]:::removed
    Login["Added: POST /api/v1/auth/login with email/password"]:::added
    Session["Added: HttpOnly session cookie"]:::added
    Csrf["Added: GET /api/v1/auth/csrf for write tokens"]:::added
    Security["Modified: Spring Security accepts session auth; local bearer remains non-prod only"]:::modified
    ApiCalls["Modified: React API calls send credentials and CSRF headers"]:::modified
    AdminCreate["Added: ADMIN creates SALES/MANAGER users"]:::added

    Persona --> Login --> Session --> Security --> ApiCalls
    Csrf --> ApiCalls
    Security --> AdminCreate

    classDef removed fill:#fee2e2,stroke:#ef4444,color:#7f1d1d
    classDef added fill:#dcfce7,stroke:#22c55e,color:#14532d
    classDef modified fill:#fef9c3,stroke:#eab308,color:#713f12
```

## Lead Detail And Activity Logging

```mermaid
sequenceDiagram
    actor User as Salesperson or Manager
    participant UI as React dashboard
    participant API as Spring Boot API
    participant Auth as Security + RBAC
    participant Service as LeadService
    participant DB as PostgreSQL

    User->>UI: Open lead detail and add activity
    UI->>API: GET /api/v1/leads/{id} with session cookie + X-Request-Id
    API->>Auth: Authenticate and authorize dealership/assignment access
    Auth->>Service: loadLeadDetail(user, leadId)
    Service->>DB: Read lead, customer, vehicle, source, campaign, assignment, activities
    DB-->>Service: Lead aggregate
    Service-->>API: LeadDetailResponse
    API-->>UI: ApiEnvelope<LeadDetailResponse>

    UI->>API: POST /api/v1/leads/{id}/activities with CSRF header
    API->>Auth: Check activity:create permission
    Auth->>Service: logActivity(user, leadId, request)
    Service->>DB: Insert lead_activity and touch lead updated_at
    DB-->>Service: Activity
    API-->>UI: ApiEnvelope<LeadActivityResponse>
```

## Lead Status Online Notifications

```mermaid
flowchart TD
    Previous["Previous behavior: PATCH status saved the lead and only refreshed the caller UI"]:::modified
    Stream["Added: React opens GET /api/v1/notifications/stream while authenticated"]:::added
    Capture["Modified: LeadService captures previous status before save"]:::modified
    Save["Modified: LeadService saves new status through LeadPort"]:::modified
    Recipients["Added: Notification service checks online user IDs through AppUserPort and LeadAccessPolicy"]:::added
    Deliver["Added: Online notification port sends SSE to permitted non-actor sessions"]:::added
    Offline["Removed logic: none; no offline notification table or queue"]:::removed

    Previous --> Capture --> Save --> Recipients --> Deliver
    Stream --> Deliver
    Offline -. online-only scope .-> Recipients

    classDef removed fill:#fee2e2,stroke:#ef4444,color:#7f1d1d
    classDef added fill:#dcfce7,stroke:#22c55e,color:#14532d
    classDef modified fill:#fef9c3,stroke:#eab308,color:#713f12
```
