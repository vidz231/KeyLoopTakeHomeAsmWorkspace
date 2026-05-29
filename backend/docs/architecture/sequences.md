# Sequence Diagrams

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
    UI->>API: GET /api/v1/leads/{id} with Authorization + X-Request-Id
    API->>Auth: Authenticate and authorize dealership/assignment access
    Auth->>Service: loadLeadDetail(user, leadId)
    Service->>DB: Read lead, customer, vehicle, source, campaign, assignment, activities
    DB-->>Service: Lead aggregate
    Service-->>API: LeadDetailResponse
    API-->>UI: ApiEnvelope<LeadDetailResponse>

    UI->>API: POST /api/v1/leads/{id}/activities
    API->>Auth: Check activity:create permission
    Auth->>Service: logActivity(user, leadId, request)
    Service->>DB: Insert lead_activity and touch lead updated_at
    DB-->>Service: Activity
    API-->>UI: ApiEnvelope<LeadActivityResponse>
```
