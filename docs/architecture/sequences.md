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
    Service->>DB: Insert lead_activity and apply lifecycle policy
    Service->>DB: For NEW contact activity, update lead to CONTACTED and insert STATUS_CHANGE
    DB-->>Service: Activity and optional status audit
    API-->>UI: ApiEnvelope<LeadActivityResponse>
```

## Follow-Up Driven Status Lifecycle

```mermaid
flowchart TD
    OldSalesPatch["Previous: SALES could manually PATCH lead status"]:::removed
    OldActivity["Previous: activity saved and only touched updated_at"]:::modified
    NewPolicy["Added: LeadStatusLifecyclePolicy"]:::added
    AutoContact["Added: NEW + CALL/EMAIL/SMS/MEETING becomes CONTACTED"]:::added
    NoteNoChange["Added: NOTE and non-NEW statuses do not auto-change status"]:::added
    ManagerPatch["Modified: manual PATCH status limited to MANAGER/ADMIN"]:::modified
    UiRoleGate["Modified: UI status control follows manager/admin permission"]:::modified

    OldSalesPatch --> ManagerPatch
    OldActivity --> NewPolicy --> AutoContact
    NewPolicy --> NoteNoChange
    ManagerPatch --> UiRoleGate

    classDef removed fill:#fee2e2,stroke:#ef4444,color:#7f1d1d
    classDef added fill:#dcfce7,stroke:#22c55e,color:#14532d
    classDef modified fill:#fef9c3,stroke:#eab308,color:#713f12
```

## Sales Closure Request And Manager Review

```mermaid
flowchart LR
    Sales["Sales requests CLOSED_WON/CLOSED_LOST"]:::added
    Request["New: lead_closure_requests PENDING"]:::added
    Queue["New: manager pending-closure queue"]:::added
    Approve["Modified: manager approval changes official lead status and appends STATUS_CHANGE"]:::modified
    Reject["Added: manager rejection leaves lead status unchanged"]:::added
    OldNote["Previous: manager inferred closure from notes"]:::removed
    ManualClose["Modified: manual manager close resolves any pending request"]:::modified

    OldNote --> Queue
    Sales --> Request --> Queue
    Queue --> Approve
    Queue --> Reject
    ManualClose --> Request

    classDef removed fill:#fee2e2,stroke:#ef4444,color:#7f1d1d
    classDef added fill:#dcfce7,stroke:#22c55e,color:#14532d
    classDef modified fill:#fef9c3,stroke:#eab308,color:#713f12
```

## Realtime Lead Dashboard Refresh

```mermaid
flowchart TD
    Mutation["Modified: existing create/status/assignment/activity/closure endpoints"]:::modified --> Service["Modified: services save lead changes through existing ports"]:::modified
    Service --> Commit["Added: register lead event after transaction commit"]:::added
    Commit --> Redis["Added: Redis Pub/Sub lead event channel"]:::added
    Redis --> Stream["Modified: GET /api/v1/leads/events delivers Redis messages to local SSE sinks"]:::modified
    Stream --> UI["Added: EventSource receives lead-changed"]:::added
    UI --> Cache["Modified: React Query patches status and invalidates leads, summary, detail, closure queue"]:::modified
    Manual["Removed: cross-session changes require manual Refresh"]:::removed

    classDef removed fill:#fee2e2,stroke:#ef4444,color:#7f1d1d
    classDef added fill:#dcfce7,stroke:#22c55e,color:#14532d
    classDef modified fill:#fef9c3,stroke:#eab308,color:#713f12
```

## Lead Status Persistent Notifications

```mermaid
flowchart TD
    Old["Previous behavior: status change only delivered online SSE notification"]:::modified
    Persist["Added: create persisted notification rows with status/closure JSONB payload"]:::added
    Resolve["Modified: recipients are all eligible users, not only online users"]:::modified
    Stream["Modified: online users receive persisted notification over status/closure SSE names"]:::modified
    Inbox["Added: bell menu loads unread/read notifications from API"]:::added
    Read["Added: mark one or all notifications read"]:::added
    Cleanup["Added: delete read notifications 30 days after read_at"]:::added
    Removed["Removed logic: none; online-only notification storage is superseded"]:::removed

    Old --> Persist --> Resolve --> Stream
    Persist --> Inbox --> Read --> Cleanup
    Removed -. superseded by persistence .-> Persist

    classDef removed fill:#fee2e2,stroke:#ef4444,color:#7f1d1d
    classDef added fill:#dcfce7,stroke:#22c55e,color:#14532d
    classDef modified fill:#fef9c3,stroke:#eab308,color:#713f12
```
