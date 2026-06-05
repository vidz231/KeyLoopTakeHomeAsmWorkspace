# Data Dictionary

The dictionary below is sourced from Flyway migrations under `src/main/resources/db/migration`. Where API request validation is stricter or clarifies intent, the validation note is included in the description.

## `dealerships`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Dealership identifier and tenant boundary. |
| `code` | `varchar(50)` | Yes | Seed/admin provided | Unique | Stable dealership code used for operations and support. |
| `name` | `varchar(160)` | Yes | Seed/admin provided | None | Display name of the dealership. |
| `timezone` | `varchar(80)` | Yes | Seed/admin provided | None | Dealership timezone for local operational reporting. |
| `created_at` | `timestamptz` | Yes | Application/seed timestamp | None | Row creation timestamp. |
| `updated_at` | `timestamptz` | Yes | Application/seed timestamp | None | Last update timestamp. |

## `app_users`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Authenticated staff or integration user identifier. |
| `dealership_id` | `uuid` | Yes | Caller/admin selected | FK to `dealerships(id)` | Tenant scope for authorization and data visibility. |
| `email` | `varchar(320)` | Yes | Admin provided | Unique index `ux_app_users_dealership_email` on `(dealership_id, lower(email))`; global unique index `ux_app_users_email` on `lower(email)` | Login/contact email, globally unique case-insensitively for email/password login. |
| `display_name` | `varchar(160)` | Yes | Admin provided | None | Human-readable staff name shown in assignment/activity responses. |
| `password_hash` | `varchar(255)` | Yes | Password encoder | None | BCrypt password hash used for email/password login; plaintext passwords are never stored. |
| `role` | `varchar(40)` | Yes | Admin provided | Check `WEBSITE_INTEGRATION`, `SALES`, `MANAGER`, `ADMIN` | RBAC role loaded from the database after authentication. |
| `active` | `boolean` | Yes | Admin provided | None | Inactive users cannot authenticate for lead APIs. |
| `created_at` | `timestamptz` | Yes | Application/seed timestamp | None | Row creation timestamp. |
| `updated_at` | `timestamptz` | Yes | Application/seed timestamp | None | Last update timestamp. |

## `customers`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Customer profile identifier. |
| `dealership_id` | `uuid` | Yes | Derived from caller | FK to `dealerships(id)` | Tenant scope for the customer. |
| `first_name` | `varchar(120)` | Yes | API request | None | Customer first name; API requires non-blank and max 120 characters. |
| `last_name` | `varchar(120)` | Yes | API request | None | Customer last name; API requires non-blank and max 120 characters. |
| `email` | `varchar(320)` | No | API request | Partial index `ix_customers_dealership_email` on `(dealership_id, lower(email)) where email is not null` | Optional email; API max 320 characters; used to reuse a customer within a dealership when present. |
| `phone` | `varchar(40)` | No | API request | Partial index `ix_customers_dealership_phone` on `(dealership_id, phone) where phone is not null` | Optional phone number; API max 40 characters. |
| `created_at` | `timestamptz` | Yes | Application timestamp | None | Row creation timestamp. |
| `updated_at` | `timestamptz` | Yes | Application timestamp | None | Last update timestamp. |

## `vehicles`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Vehicle-of-interest identifier. |
| `dealership_id` | `uuid` | Yes | Derived from caller | FK to `dealerships(id)` | Tenant scope for the vehicle record. |
| `vin` | `varchar(17)` | No | API request | Partial unique index `ux_vehicles_dealership_vin` on `(dealership_id, upper(vin)) where vin is not null` | Optional VIN; API max 17 characters; unique within dealership when present. |
| `make` | `varchar(80)` | Yes | API request | None | Vehicle make; API requires non-blank and max 80 characters. |
| `model` | `varchar(80)` | Yes | API request | None | Vehicle model; API requires non-blank and max 80 characters. |
| `model_year` | `integer` | No | API request | None | Optional model year; no database range constraint in v1. |
| `registration_number` | `varchar(40)` | No | API request | Partial index `ix_vehicles_dealership_registration` on `(dealership_id, registration_number) where registration_number is not null` | Optional registration number; API max 40 characters. |
| `created_at` | `timestamptz` | Yes | Application timestamp | None | Row creation timestamp. |
| `updated_at` | `timestamptz` | Yes | Application timestamp | None | Last update timestamp. |

## `lead_sources`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application/seed generated | Primary key | Lead source identifier. |
| `code` | `varchar(50)` | Yes | Seed/admin provided | Unique | Source code referenced by `CreateLeadRequest.sourceCode`; API requires non-blank and max 50 characters. |
| `name` | `varchar(120)` | Yes | Seed/admin provided | None | Display name for the lead source. |
| `channel` | `varchar(40)` | Yes | Seed/admin provided | Check `WEBSITE`, `PHONE`, `EMAIL`, `THIRD_PARTY` | Source channel used for attribution/reporting. |
| `active` | `boolean` | Yes | Seed/admin provided | None | Indicates whether the source is available for lead creation. |

## `campaigns`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application/seed generated | Primary key | Marketing campaign identifier. |
| `dealership_id` | `uuid` | Yes | Admin selected | FK to `dealerships(id)`; index `ix_campaigns_dealership_status` with `status` | Tenant scope for campaign attribution. |
| `name` | `varchar(160)` | Yes | Admin provided | None | Campaign display name. |
| `status` | `varchar(40)` | Yes | Admin provided | Check `DRAFT`, `ACTIVE`, `PAUSED`, `ENDED`; index `ix_campaigns_dealership_status` | Campaign lifecycle state. |
| `starts_at` | `timestamptz` | No | Admin provided | None | Optional campaign start timestamp. |
| `ends_at` | `timestamptz` | No | Admin provided | None | Optional campaign end timestamp. |
| `created_at` | `timestamptz` | Yes | Application/seed timestamp | None | Row creation timestamp. |
| `updated_at` | `timestamptz` | Yes | Application/seed timestamp | None | Last update timestamp. |

## `leads`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Lead identifier used by REST endpoints. |
| `dealership_id` | `uuid` | Yes | Derived from caller | FK to `dealerships(id)`; index `ix_leads_dealership_status_received` with `status`, `received_at desc` | Tenant boundary for lead access. |
| `customer_id` | `uuid` | Yes | Created/reused from request | FK to `customers(id)` | Customer who submitted the lead. |
| `vehicle_id` | `uuid` | Yes | Created/reused from request | FK to `vehicles(id)` | Vehicle of interest. |
| `source_id` | `uuid` | Yes | Resolved from `sourceCode` | FK to `lead_sources(id)`; index `ix_leads_source` | Lead origin/source taxonomy. |
| `campaign_id` | `uuid` | No | API request | FK to `campaigns(id)`; partial index `ix_leads_campaign where campaign_id is not null` | Optional marketing campaign attribution. |
| `status` | `varchar(40)` | Yes | Application default `NEW` | Check `NEW`, `CONTACTED`, `QUALIFIED`, `APPOINTMENT_SET`, `CLOSED_WON`, `CLOSED_LOST`; index `ix_leads_dealership_status_received` | Official sales pipeline status. Managers/admins can manually set any valid status; customer-contact activities automatically move only `NEW` leads to `CONTACTED`; sales closure requests do not change this field until manager/admin approval. |
| `priority` | `varchar(40)` | Yes | API request or application default `NORMAL` | Check `LOW`, `NORMAL`, `HIGH`, `URGENT` | Lead priority for inbox sorting/triage. |
| `inquiry_message` | `varchar(2000)` | No | API request | None | Optional customer inquiry body; API max 2000 characters. |
| `received_at` | `timestamptz` | Yes | API request or application timestamp | Index `ix_leads_dealership_status_received` | Time the lead was received from the channel. |
| `created_at` | `timestamptz` | Yes | Application timestamp | None | Row creation timestamp. |
| `updated_at` | `timestamptz` | Yes | Application timestamp | None | Last update timestamp; touched by status, assignment, and activity changes. |

## `lead_assignments`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Assignment history row identifier. |
| `lead_id` | `uuid` | Yes | Path parameter | FK to `leads(id) on delete cascade`; partial unique index `ux_lead_assignments_active where ended_at is null` | Lead being assigned; deleting a lead removes assignment history. |
| `assigned_to_user_id` | `uuid` | Yes | API request | FK to `app_users(id)`; partial index `ix_lead_assignments_assigned_to_active` with `lead_id where ended_at is null` | Active salesperson/owner receiving the lead. |
| `assigned_by_user_id` | `uuid` | Yes | Authenticated user | FK to `app_users(id)` | Manager/admin who performed the assignment. |
| `assigned_at` | `timestamptz` | Yes | Application timestamp | None | Time the assignment became active. |
| `ended_at` | `timestamptz` | No | Application timestamp when reassigned | Partial unique index `ux_lead_assignments_active where ended_at is null` | Null means active; set when reassignment closes the row. |

## `lead_activities`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Activity identifier. |
| `lead_id` | `uuid` | Yes | Path parameter | FK to `leads(id) on delete cascade`; index `ix_lead_activities_lead_timeline` with `occurred_at`, `created_at` | Lead whose timeline owns the activity. |
| `actor_user_id` | `uuid` | Yes | Authenticated user | FK to `app_users(id)` | User who logged the activity. |
| `type` | `varchar(40)` | Yes | API request or status update | Check `CALL`, `EMAIL`, `SMS`, `NOTE`, `MEETING`, `STATUS_CHANGE` | Activity category; manual status updates and automatic `NEW` to `CONTACTED` activity transitions create `STATUS_CHANGE` audit rows automatically. |
| `summary` | `varchar(220)` | Yes | API request | None | Short activity summary; API requires non-blank and max 220 characters. |
| `notes` | `varchar(2000)` | No | API request | None | Optional activity notes; API max 2000 characters. |
| `occurred_at` | `timestamptz` | Yes | API request or application timestamp | Index `ix_lead_activities_lead_timeline` | When the activity happened; timeline sorts by this then `created_at`. |
| `next_follow_up_at` | `timestamptz` | No | API request | None | Optional next follow-up timestamp. |
| `previous_status` | `varchar(40)` | No | Status update or automatic lifecycle transition | Check `NEW`, `CONTACTED`, `QUALIFIED`, `APPOINTMENT_SET`, `CLOSED_WON`, `CLOSED_LOST` when present | Previous lead status for `STATUS_CHANGE` rows. |
| `new_status` | `varchar(40)` | No | Status update or automatic lifecycle transition | Check `NEW`, `CONTACTED`, `QUALIFIED`, `APPOINTMENT_SET`, `CLOSED_WON`, `CLOSED_LOST` when present | New lead status for `STATUS_CHANGE` rows. |
| `created_at` | `timestamptz` | Yes | Application timestamp | Index `ix_lead_activities_lead_timeline` | Time the activity row was created. |

## `lead_follow_ups`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Follow-up task identifier. |
| `lead_id` | `uuid` | Yes | Path parameter | FK to `leads(id) on delete cascade`; index `ix_lead_follow_ups_lead_status_due` | Lead that owns the follow-up. |
| `created_from_activity_id` | `uuid` | No | Activity logging | FK to `lead_activities(id) on delete set null` | Activity that scheduled the task. |
| `completion_activity_id` | `uuid` | No | Activity logging | FK to `lead_activities(id) on delete set null` | Activity that completed the task. |
| `due_at` | `timestamptz` | Yes | API request | Partial index `ix_lead_follow_ups_open_due` for open due lookup | Due timestamp used by the inbox due queue and dashboard count. |
| `status` | `varchar(40)` | Yes | Application state | Check `OPEN`, `COMPLETED`; completion consistency check | Task lifecycle state. |
| `completed_by_user_id` | `uuid` | No | Authenticated completing user | FK to `app_users(id)` | User who completed the task. |
| `completed_at` | `timestamptz` | No | Completing activity occurrence time | Completion consistency check | Time the follow-up was completed. |
| `created_at` | `timestamptz` | Yes | Application timestamp | None | Time the task was created. |
| `updated_at` | `timestamptz` | Yes | Application timestamp | None | Time the task was last changed. |

## `lead_closure_requests`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Closure request identifier used by review endpoint. |
| `lead_id` | `uuid` | Yes | Path parameter | FK to `leads(id) on delete cascade`; partial unique index `ux_lead_closure_requests_pending_lead where status = 'PENDING'`; index `ix_lead_closure_requests_lead_status` | Lead whose closure is being requested. |
| `requested_status` | `varchar(40)` | Yes | API request | Check `CLOSED_WON`, `CLOSED_LOST` | Requested official closed status. |
| `reason` | `varchar(2000)` | Yes | API request | Non-blank check | Salesperson-provided closure reason. |
| `requested_by_user_id` | `uuid` | Yes | Authenticated salesperson | FK to `app_users(id)` | Salesperson who submitted the request. |
| `status` | `varchar(40)` | Yes | Application state | Check `PENDING`, `APPROVED`, `REJECTED`; index `ix_lead_closure_requests_status_created` | Review lifecycle state. |
| `reviewed_by_user_id` | `uuid` | No | Authenticated reviewer | FK to `app_users(id)`; review consistency check | Manager/admin who approved or rejected the request. |
| `reviewed_at` | `timestamptz` | No | Application timestamp | Review consistency check | Time the request was reviewed. |
| `reviewer_note` | `varchar(2000)` | No | API request or manual status resolution | None | Optional reviewer note for the requester. |
| `created_at` | `timestamptz` | Yes | Application timestamp | Index `ix_lead_closure_requests_status_created` | Time the request was created. |
| `updated_at` | `timestamptz` | Yes | Application timestamp | None | Time the request was last changed. |

## `notifications`

| Column | Type | Required | Default/source | Constraints/indexes | Description |
|---|---|---|---|---|---|
| `id` | `uuid` | Yes | Application generated | Primary key | Notification identifier returned by the notification APIs and SSE events. |
| `recipient_user_id` | `uuid` | Yes | Eligible active staff recipient | FK to `app_users(id) on delete cascade`; index `ix_notifications_recipient_read_created` with `read_at`, `created_at desc` | User who owns the notification. Owner scope is enforced for read actions. |
| `lead_id` | `uuid` | Yes | Status-changed lead | FK to `leads(id) on delete cascade` | Lead that triggered the notification. |
| `actor_user_id` | `uuid` | Yes | Authenticated event actor | FK to `app_users(id)` | User who triggered the notification. The actor is excluded from status-change and closure-request manager recipients. |
| `type` | `varchar(80)` | Yes | Application notification type | None | Notification type: `LEAD_STATUS_CHANGED`, `LEAD_CLOSURE_REQUESTED`, or `LEAD_CLOSURE_DECIDED`. |
| `payload` | `jsonb` | Yes | Application payload mapper | None | Typed event metadata for status changes, closure requests, or closure decisions. |
| `created_at` | `timestamptz` | Yes | Application timestamp | Index `ix_notifications_recipient_read_created` | Time the unread notification was created. |
| `read_at` | `timestamptz` | No | Set by read API | Index `ix_notifications_recipient_read_created` | Null means unread; non-null means read. |
| `expires_at` | `timestamptz` | No | `read_at + 30 days` | Partial index `ix_notifications_expires_at where expires_at is not null` | Retention cutoff for read notifications. Unread notifications keep this null. |

## Constraints And Indexes

- `app_users.role`: one of `WEBSITE_INTEGRATION`, `SALES`, `MANAGER`, `ADMIN`.
- `leads.status`: one of `NEW`, `CONTACTED`, `QUALIFIED`, `APPOINTMENT_SET`, `CLOSED_WON`, `CLOSED_LOST`.
- `leads.priority`: one of `LOW`, `NORMAL`, `HIGH`, `URGENT`.
- `lead_activities.type`: one of `CALL`, `EMAIL`, `SMS`, `NOTE`, `MEETING`, `STATUS_CHANGE`.
- `lead_follow_ups.status`: one of `OPEN`, `COMPLETED`; completed rows require `completed_at`, `completed_by_user_id`, and `completion_activity_id`.
- `lead_closure_requests.status`: one of `PENDING`, `APPROVED`, `REJECTED`; reviewed rows require `reviewed_at` and `reviewed_by_user_id`.
- Active assignments are enforced with a partial unique index on `lead_assignments(lead_id) where ended_at is null`.
- One pending closure request per lead is enforced with a partial unique index on `lead_closure_requests(lead_id) where status = 'PENDING'`.
- Lead inbox queries are supported by indexes on dealership/status, received date, source, campaign, customer, vehicle, assignment, open follow-up due date, and activity timeline ordering.
- Notification inbox queries are supported by `notifications(recipient_user_id, read_at, created_at desc)`.
- Notification retention cleanup uses the partial `notifications(expires_at)` index and deletes only rows whose `expires_at <= now`.
- Customers and vehicles remain dealership-scoped to preserve tenant boundaries.
