# Entity Relationship Diagram

```mermaid
erDiagram
    DEALERSHIP ||--o{ APP_USER : employs
    DEALERSHIP ||--o{ CUSTOMER : owns
    DEALERSHIP ||--o{ VEHICLE : lists
    DEALERSHIP ||--o{ CAMPAIGN : runs
    LEAD_SOURCE ||--o{ LEAD : originates
    CUSTOMER ||--o{ LEAD : submits
    VEHICLE ||--o{ LEAD : concerns
    CAMPAIGN ||--o{ LEAD : attributes
    LEAD ||--o{ LEAD_ACTIVITY : has
    LEAD ||--o{ LEAD_FOLLOW_UP : schedules
    LEAD ||--o{ LEAD_CLOSURE_REQUEST : requests
    LEAD ||--o{ LEAD_ASSIGNMENT : assigned_by
    LEAD ||--o{ NOTIFICATION : triggers
    APP_USER ||--o{ LEAD_ACTIVITY : logs
    APP_USER ||--o{ LEAD_FOLLOW_UP : completes
    APP_USER ||--o{ LEAD_CLOSURE_REQUEST : requests
    APP_USER ||--o{ LEAD_CLOSURE_REQUEST : reviews
    APP_USER ||--o{ LEAD_ASSIGNMENT : receives
    APP_USER ||--o{ NOTIFICATION : receives
    APP_USER ||--o{ NOTIFICATION : acts_in
```

## Table Design

| Table | Purpose | Key Columns And Rules |
|---|---|---|
| `dealerships` | Tenant boundary | `id uuid pk`, `code unique`, `name`, `timezone`, `created_at`, `updated_at` |
| `app_users` | Authenticated staff | `id uuid pk`, `dealership_id fk`, `email`, `display_name`, `role`, `active`, unique dealership/email |
| `customers` | Lead customer profile | `id uuid pk`, `dealership_id fk`, `first_name`, `last_name`, `email`, `phone`, audit timestamps |
| `vehicles` | Vehicle of interest | `id uuid pk`, `dealership_id fk`, `vin`, `make`, `model`, `model_year`, `registration_number`, unique dealership/VIN when VIN is present |
| `lead_sources` | Website/source taxonomy | `id uuid pk`, `code unique`, `name`, `channel`, `active` |
| `campaigns` | Marketing attribution | `id uuid pk`, `dealership_id fk`, `name`, `status`, `starts_at`, `ends_at`, audit timestamps |
| `leads` | Core sales lead | `id uuid pk`, dealership/customer/vehicle/source/campaign FKs, `status`, `priority`, `inquiry_message`, `received_at`, audit timestamps |
| `lead_assignments` | Assignment history | `id uuid pk`, `lead_id fk`, `assigned_to_user_id fk`, `assigned_by_user_id fk`, `assigned_at`, `ended_at` |
| `lead_activities` | Follow-up and status audit log | `id uuid pk`, `lead_id fk`, `actor_user_id fk`, `type`, `summary`, `notes`, `occurred_at`, `next_follow_up_at`, `previous_status`, `new_status`, `created_at` |
| `lead_follow_ups` | Follow-up task queue | `id uuid pk`, `lead_id fk`, `created_from_activity_id fk`, `completion_activity_id fk`, `due_at`, `status`, `completed_by_user_id fk`, `completed_at`, audit timestamps |
| `lead_closure_requests` | Sales closure request and manager review queue | `id uuid pk`, `lead_id fk`, `requested_status`, `reason`, `requested_by_user_id fk`, `status`, `reviewed_by_user_id fk`, `reviewed_at`, `reviewer_note`, audit timestamps; one pending row per lead |
| `notifications` | Persistent lead notifications | `id uuid pk`, `recipient_user_id fk`, `lead_id fk`, `actor_user_id fk`, `type`, `payload jsonb`, `created_at`, `read_at`, `expires_at` |

## Normalization Notes

- Customer, vehicle, campaign, and source are separated from leads to avoid repeating groups and to support future reporting.
- Assignment is modeled as a history table rather than a column on `leads`, so reassignment is auditable.
- Activity is append-only in the v1 API. Customer-contact activity can advance a `NEW` lead to `CONTACTED`, while notes and existing pipeline states do not restart or reopen the lifecycle automatically.
- Follow-up tasks are separated from activity history so due queue state and completion can change without mutating timeline rows.
- Closure requests are separated from `leads.status` so sales can request `CLOSED_WON` or `CLOSED_LOST` without changing the official lifecycle until manager/admin approval.
- Notification payloads use JSONB for event-specific display metadata while retaining relational links to the recipient, actor, and lead for ownership and cleanup rules.
