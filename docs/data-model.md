# Data Model

## ERD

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
    LEAD ||--o{ LEAD_ASSIGNMENT : assigned_by
    APP_USER ||--o{ LEAD_ACTIVITY : logs
    APP_USER ||--o{ LEAD_ASSIGNMENT : receives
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
| `lead_activities` | Follow-up log | `id uuid pk`, `lead_id fk`, `actor_user_id fk`, `type`, `summary`, `notes`, `occurred_at`, `next_follow_up_at`, `created_at` |

## Constraints And Indexes

- `app_users.role`: one of `WEBSITE_INTEGRATION`, `SALES`, `MANAGER`, `ADMIN`.
- `leads.status`: one of `NEW`, `CONTACTED`, `QUALIFIED`, `APPOINTMENT_SET`, `CLOSED_WON`, `CLOSED_LOST`.
- `leads.priority`: one of `LOW`, `NORMAL`, `HIGH`, `URGENT`.
- `lead_activities.type`: one of `CALL`, `EMAIL`, `SMS`, `NOTE`, `MEETING`.
- Active assignments are enforced with a partial unique index on `lead_assignments(lead_id) where ended_at is null`.
- Lead inbox queries are supported by indexes on dealership/status, received date, source, campaign, customer, vehicle, assignment, and activity timeline ordering.
- Customers and vehicles remain dealership-scoped to preserve tenant boundaries.

## RBAC Permissions

| Role | Permissions |
|---|---|
| `WEBSITE_INTEGRATION` | `lead:create:web` only |
| `SALES` | Read assigned leads, read assigned lead detail, create activities on assigned leads, update assigned lead status |
| `MANAGER` | Read dealership leads, assign/reassign leads, update dealership lead status, create activities |
| `ADMIN` | All manager permissions plus manage users, campaigns, sources, and dealership configuration |

## Normalization Notes

- Customer, vehicle, campaign, and source are separated from leads to avoid repeating groups and to support future reporting.
- Assignment is modeled as a history table rather than a column on `leads`, so reassignment is auditable.
- Activity is append-only in the v1 API. This keeps follow-up history reliable and easy to reason about.
