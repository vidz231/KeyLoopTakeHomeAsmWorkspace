# 04 - Use Cases

Mermaid does not provide a native UML use-case diagram, so this documentation uses a `flowchart` to show actors and use cases.

```mermaid
flowchart LR
    WebsiteIntegration["Website Integration"] --> CreateLead["Create Website Lead"]
    Sales["Salesperson"] --> ViewInbox["View Lead Inbox"]
    Sales --> ViewDetail["View Lead Detail"]
    Sales --> LogActivity["Log Follow-up Activity"]
    Sales --> RequestClosure["Request Lead Closure"]
    Sales --> ViewNotifications["View Lead Notifications"]
    Manager["Manager"] --> ViewInbox
    Manager --> ViewDetail
    Manager --> LogActivity
    Manager --> UpdateStatus
    Manager --> ReviewClosure["Review Lead Closure"]
    Manager --> ViewNotifications
    Manager --> AssignLead["Assign or Reassign Lead"]
    Admin["Admin"] --> ViewInbox
    Admin --> ViewDetail
    Admin --> LogActivity
    Admin --> UpdateStatus
    Admin --> ReviewClosure
    Admin --> ViewNotifications
    Admin --> AssignLead
    Admin --> ManageReferenceData["Manage CRM Reference Data"]

    CreateLead --> LeadApi["Spring Boot Lead Management API"]
    ViewInbox --> LeadApi
    ViewDetail --> LeadApi
    LogActivity --> LeadApi
    RequestClosure --> LeadApi
    UpdateStatus --> LeadApi
    ReviewClosure --> LeadApi
    ViewNotifications --> LeadApi
    AssignLead --> LeadApi
    ManageReferenceData -.-> CrmSchema["CRM schema + Flyway seed data"]
```

## Create Website Lead

| Field | Description |
|---|---|
| Primary actor | Website Integration |
| Goal | Create a new lead from a dealership website inquiry with customer, vehicle, source, optional campaign, priority, message, and received timestamp. |
| Trigger | Website integration submits `POST /api/v1/leads`. |
| Preconditions | Caller is authenticated as an active `WEBSITE_INTEGRATION`, `MANAGER`, or `ADMIN` user; `sourceCode` exists in `lead_sources`; optional `campaignId` belongs to the caller's dealership. |
| Main success flow | API validates the request, loads the authenticated user, resolves dealership/source/campaign, reuses a matching dealership customer by email when present, creates or reuses the vehicle where supported, persists the lead with `NEW` status, and returns `LeadDetailResponse`. |
| Postconditions | A `leads` row exists with linked customer, vehicle, source, optional campaign, audit timestamps, and request correlation logs. |
| Failure paths | Invalid request, missing source, or missing/out-of-scope campaign returns `400`; missing or inactive caller returns `401`; unsupported role returns `403`. |

## View Lead Inbox

| Field | Description |
|---|---|
| Primary actor | Salesperson, Manager, Admin |
| Goal | See a paged list of leads that the actor is authorized to work. |
| Trigger | Actor calls `GET /api/v1/leads` with optional filters for status, source, campaign, assigned user, due follow-up, pending closure request, search text, page, and limit. |
| Preconditions | Caller is authenticated and active; caller has lead read access; filters contain valid enum/UUID values when supplied. |
| Main success flow | API validates query parameters, applies RBAC scope, applies filters, loads a page of lead summaries, and returns `PagedResponse<LeadSummaryResponse>`. |
| Postconditions | No data is mutated; response contains only leads visible to the actor. |
| Failure paths | Invalid query values return `400`; unauthenticated calls return `401`; unsupported role returns `403`. |

## View Lead Detail

| Field | Description |
|---|---|
| Primary actor | Salesperson, Manager, Admin |
| Goal | Open one lead with customer, vehicle, source, campaign, active assignment, follow-up tasks, pending closure request state, and chronological activity timeline. |
| Trigger | Actor calls `GET /api/v1/leads/{leadId}`. |
| Preconditions | Caller is authenticated and active; lead exists; caller is assigned to the lead or has dealership-level lead access. |
| Main success flow | API loads the lead aggregate, checks dealership and assignment access, orders open follow-ups first, exposes pending closure request data when present, sorts activities by `occurred_at` then `created_at`, and returns `LeadDetailResponse`. |
| Postconditions | No data is mutated; response contains full lead detail, follow-up state, closure request state, and activity history visible to the actor. |
| Failure paths | Unknown lead returns `404`; lead outside caller scope returns `403` with `requestId`; unauthenticated calls return `401`. |

## Log Follow-up Activity

| Field | Description |
|---|---|
| Primary actor | Salesperson, Manager, Admin |
| Goal | Persist a call, email, SMS, note, or meeting against a lead for audit and follow-up history. |
| Trigger | Actor calls `POST /api/v1/leads/{leadId}/activities`. |
| Preconditions | Caller is authenticated and active; lead exists; caller has access to the lead; request has a valid `type` and non-blank `summary`. |
| Main success flow | API validates the request, checks `lead:activity:create`, inserts `lead_activities`, optionally creates a new open `lead_follow_ups` row from `nextFollowUpAt`, optionally completes an open follow-up from `completedFollowUpId`, automatically advances `NEW` leads to `CONTACTED` for customer-contact activities, touches the parent lead `updated_at`, publishes realtime changes, and returns `LeadActivityResponse`. |
| Postconditions | A new activity row exists and appears in the lead detail timeline; due follow-up queues reflect open task state. If the activity advanced status, a `STATUS_CHANGE` row and eligible status notifications are also created. Notes and non-`NEW` leads do not restart or reopen the lifecycle automatically. |
| Failure paths | Invalid type or blank/oversized summary returns `400`; unknown lead or follow-up returns `404`; already-completed follow-up returns `409`; out-of-scope lead returns `403` with `requestId`. |

## Update Lead Status

| Field | Description |
|---|---|
| Primary actor | Manager, Admin |
| Goal | Manually correct, close, or reopen a lead status when management review requires an explicit override. |
| Trigger | Actor calls `PATCH /api/v1/leads/{leadId}/status`. |
| Preconditions | Caller is authenticated and active as manager/admin; lead exists in the caller's dealership; requested status is a valid `LeadStatus`. |
| Main success flow | API validates the status, checks access, updates the lead status, touches `updated_at`, resolves any pending closure request when the manual status is closed, creates a `STATUS_CHANGE` activity with previous/new status and optional reason when the status changes, publishes realtime lead changes, creates persisted notifications for eligible staff, and returns the updated `LeadDetailResponse`. |
| Postconditions | Lead status, `updated_at`, activity timeline, notification state, and any pending closure request decision reflect the change; same-status requests return current detail without duplicate audit activity. |
| Failure paths | Invalid or missing status returns `400`; unknown lead returns `404`; salesperson or cross-dealership callers return `403`. |

## Request And Review Lead Closure

| Field | Description |
|---|---|
| Primary actor | Salesperson requests; Manager/Admin reviews |
| Goal | Let sales provide a formal close reason without directly changing official lead status. |
| Trigger | Sales calls `POST /api/v1/leads/{leadId}/closure-requests`; manager/admin calls `PATCH /api/v1/leads/{leadId}/closure-requests/{requestId}`. |
| Preconditions | Sales caller is actively assigned to a non-closed lead; requested status is `CLOSED_WON` or `CLOSED_LOST`; reason is non-blank and max 2000 characters. Reviewer is manager/admin in the same dealership. |
| Main success flow | The request endpoint saves a `PENDING` `lead_closure_requests` row, touches the lead, publishes realtime changes, notifies eligible managers/admins, and returns `LeadClosureRequestResponse`. The review endpoint approves or rejects the pending row; approval changes lead status to the requested closed status and appends `STATUS_CHANGE`, while rejection leaves status unchanged. Both decisions notify the requester and publish realtime updates. |
| Postconditions | Pending closure requests appear in dashboard summary, `closurePending=true` lead list, and lead detail. Reviewed requests leave the pending queue and remain auditable in `lead_closure_requests`. |
| Failure paths | Duplicate pending request or closed lead returns `409`; invalid status/reason returns `400`; unknown lead/request returns `404`; unauthorized caller returns `403`. |

## View Lead Notifications

| Field | Description |
|---|---|
| Primary actor | Salesperson, Manager, Admin |
| Goal | See missed lead status changes, closure requests, and closure decisions, then clear notifications after reading them. |
| Trigger | Actor opens the notification menu, receives a notification SSE event, marks one notification read, or marks all notifications read. |
| Preconditions | Caller is authenticated and active; persisted notification rows belong to the caller; notification recipients are active eligible users for the event type. |
| Main success flow | API returns the caller's paged notifications with unread count, marks owner-scoped rows read by setting `read_at` and `expires_at`, and streams newly persisted notifications to online recipients. |
| Postconditions | Unread notifications remain until read; read notifications are retained until their 30-day `expires_at` cleanup cutoff. |
| Failure paths | Unknown or non-owned notification IDs return `404`; unauthenticated calls return `401`; unsupported roles do not receive persisted status notifications. |

## Assign or Reassign Lead

| Field | Description |
|---|---|
| Primary actor | Manager, Admin |
| Goal | Route a lead to the correct salesperson while preserving assignment history. |
| Trigger | Actor calls `PATCH /api/v1/leads/{leadId}/assignment`. |
| Preconditions | Caller is authenticated and active; caller has `lead:assign`; lead exists in caller dealership; target user is active and belongs to the same dealership. |
| Main success flow | API validates target user, closes any active assignment with `ended_at`, creates a new active assignment, touches the lead, and returns `LeadAssignmentResponse`. |
| Postconditions | At most one active assignment exists for the lead; previous assignment history remains auditable. |
| Failure paths | Salesperson caller returns `403`; unknown lead returns `404`; missing, inactive, non-sales, or cross-dealership assignee returns `400`; database partial unique index prevents two active assignments. |

## Manage CRM Reference Data

| Field | Description |
|---|---|
| Primary actor | Admin |
| Goal | Maintain dealership configuration, users, campaigns, and lead source taxonomy for future operational use. |
| Trigger | Admin maintenance action outside the implemented v1 lead-flow endpoints. |
| Preconditions | Actor is authenticated as `ADMIN`; data must respect tenant boundaries and the constraints documented in the data dictionary. |
| Main success flow | Current submission stores this reference data through Flyway seed data and the CRM schema; admin management endpoints are documented as an RBAC capability but are not part of the v1 implemented REST surface. |
| Postconditions | Reference rows remain available for lead creation, attribution, filtering, and authorization. |
| Failure paths | Invalid enum values, duplicate unique keys, or cross-dealership references are rejected by schema constraints or future admin API validation. |
