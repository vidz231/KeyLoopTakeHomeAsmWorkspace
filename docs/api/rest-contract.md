# REST API Contract

## Auth

Dashboard calls use email/password login with an HttpOnly session cookie. Mutating session-authenticated requests must include the CSRF token returned by `GET /api/v1/auth/csrf`.

```http
GET /api/v1/auth/csrf
POST /api/v1/auth/login
POST /api/v1/auth/logout
```

Login request:

```json
{
  "email": "mia.manager@example.com",
  "password": "KeyloopDemo!2026"
}
```

Local and test cURL calls can also use:

```text
Authorization: Bearer user:<uuid>
```

The UUID must match an active `app_users.id` row. Role and dealership scope are loaded from the database. The local bearer path is disabled under the `prod` profile.

## Common Response Shapes

```java
record ApiEnvelope<T>(T data, String message, int statusCode) {}
record ApiError(Instant timestamp, int status, String error, String message, String path, String requestId) {}
```

Success responses use:

```json
{
  "data": {},
  "message": "OK",
  "statusCode": 200
}
```

Errors include `requestId`:

```json
{
  "timestamp": "2026-05-29T09:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Access denied",
  "path": "/api/v1/leads/70000000-0000-0000-0000-000000000004",
  "requestId": "demo-request"
}
```

## Endpoints

| Method | Path | Permission | Response |
|---|---|---|---|
| `GET` | `/api/v1/auth/csrf` | anonymous | `ApiEnvelope<CsrfTokenResponse>` |
| `POST` | `/api/v1/auth/login` | anonymous staff credentials | `ApiEnvelope<CurrentUserResponse>` |
| `POST` | `/api/v1/auth/logout` | authenticated session | `ApiEnvelope<Void>` |
| `GET` | `/api/v1/leads` | `lead:read` | `ApiEnvelope<PagedResponse<LeadSummaryResponse>>` |
| `GET` | `/api/v1/leads/dashboard-summary` | `lead:read` | `ApiEnvelope<DashboardSummaryResponse>` |
| `GET` | `/api/v1/leads/events` | `lead:read` | `text/event-stream` |
| `POST` | `/api/v1/leads` | `lead:create:web` or manager/admin | `ApiEnvelope<LeadDetailResponse>` |
| `GET` | `/api/v1/leads/{leadId}` | assigned/dealership access | `ApiEnvelope<LeadDetailResponse>` |
| `PATCH` | `/api/v1/leads/{leadId}/status` | manager/admin status update permission | `ApiEnvelope<LeadDetailResponse>` |
| `PATCH` | `/api/v1/leads/{leadId}/assignment` | `lead:assign` | `ApiEnvelope<LeadAssignmentResponse>` |
| `POST` | `/api/v1/leads/{leadId}/activities` | `lead:activity:create` | `ApiEnvelope<LeadActivityResponse>` |
| `POST` | `/api/v1/leads/{leadId}/closure-requests` | assigned salesperson | `ApiEnvelope<LeadClosureRequestResponse>` |
| `PATCH` | `/api/v1/leads/{leadId}/closure-requests/{requestId}` | manager/admin closure review | `ApiEnvelope<LeadDetailResponse>` |
| `GET` | `/api/v1/notifications` | authenticated active user | `ApiEnvelope<NotificationListResponse>` |
| `PATCH` | `/api/v1/notifications/{notificationId}/read` | notification owner | `ApiEnvelope<LeadNotificationResponse>` |
| `PATCH` | `/api/v1/notifications/read-all` | authenticated active user | `ApiEnvelope<MarkAllNotificationsReadResponse>` |
| `GET` | `/api/v1/notifications/stream` | authenticated active user | `text/event-stream` |
| `GET` | `/api/v1/me` | authenticated active user | `ApiEnvelope<CurrentUserResponse>` |
| `GET` | `/api/v1/reference-data` | authenticated active user | `ApiEnvelope<ReferenceDataResponse>` |
| `POST` | `/api/v1/users` | admin only | `ApiEnvelope<StaffUserResponse>` |

## Create Staff User

Only `ADMIN` users can create staff accounts, and v1 allows only `SALES` and `MANAGER` roles.

```json
{
  "email": "new.sales@example.com",
  "displayName": "New Sales",
  "role": "SALES",
  "password": "CreatedDemo!2026",
  "passwordConfirmation": "CreatedDemo!2026"
}
```

Duplicate email addresses return `409 Conflict`.

## Lead Inbox

```http
GET /api/v1/leads?status=NEW&sourceCode=WEB&campaignId=<uuid>&assignedUserId=<uuid>&followUpDue=true&closurePending=true&q=smith&page=0&limit=20
```

Sales users only see assigned leads. Managers and admins see dealership leads.

Lead summaries include `lastActivity`, `nextOpenFollowUp`, compatibility timestamp `nextFollowUpAt`, and `pendingClosureRequest` so the dashboard can show recent work, pending follow-up, and manager closure queue state without opening every detail sheet. Leads with no activity, open follow-up, or pending closure request return `null` for those fields. `followUpDue=true` filters to leads with an `OPEN` follow-up whose `dueAt <= now`; `closurePending=true` filters to leads with a `PENDING` closure request.

## Lead Realtime Events

```http
GET /api/v1/leads/events
```

The dashboard opens this Server-Sent Events stream with the authenticated session cookie. Managers and admins receive dealership lead events. Sales users receive events only for leads currently assigned to them or removed from them by assignment changes.

Lead change messages use event name `lead-changed` and data shape:

```json
{
  "eventId": "95000000-0000-0000-0000-000000000001",
  "leadId": "70000000-0000-0000-0000-000000000001",
  "changeType": "STATUS_CHANGED",
  "changedAt": "2026-05-29T09:00:00Z",
  "status": "CONTACTED"
}
```

`changeType` can be `CREATED`, `STATUS_CHANGED`, `ASSIGNMENT_CHANGED`, `ACTIVITY_LOGGED`, `CLOSURE_REQUESTED`, or `CLOSURE_REQUEST_DECIDED`. The `status` field is populated only for `STATUS_CHANGED` events. Event delivery uses Redis Pub/Sub and remains best-effort; the REST endpoints remain the source of truth after the frontend receives an event.

## Dashboard Summary

```http
GET /api/v1/leads/dashboard-summary
```

Returns scoped counts for the current authenticated user:

```json
{
  "totalLeads": 3,
  "newLeads": 2,
  "contactedLeads": 1,
  "unassignedLeads": 1,
  "followUpsDue": 0,
  "closureRequestsPending": 1
}
```

`followUpsDue` counts visible leads with open due rows in `lead_follow_ups`; it no longer scans historical activity timestamps. `closureRequestsPending` counts visible leads with a pending closure request.

## Current User And Reference Data

The frontend uses these endpoints to avoid hard-coded dealership metadata:

```http
GET /api/v1/me
GET /api/v1/reference-data
```

Reference data includes the current user, active dealership sales users, active lead sources, dealership campaigns, lead statuses, priorities, and activity types.

## Create Lead

```json
{
  "customer": {
    "firstName": "Sam",
    "lastName": "Taylor",
    "email": "sam.taylor@example.com",
    "phone": "+441234567890"
  },
  "vehicle": {
    "vin": "WBA00000000000001",
    "make": "BMW",
    "model": "i4",
    "modelYear": 2025,
    "registrationNumber": "KL25 SAM"
  },
  "sourceCode": "WEB",
  "campaignId": "60000000-0000-0000-0000-000000000001",
  "priority": "HIGH",
  "inquiryMessage": "Interested in a test drive this weekend.",
  "receivedAt": "2026-05-29T09:00:00Z"
}
```

## Update Status

```json
{
  "status": "CONTACTED",
  "reason": "Customer confirmed email follow-up."
}
```

Only `MANAGER` and `ADMIN` users can call the manual status endpoint. They may submit any valid `LeadStatus`, including a deliberate correction or reopening from `CLOSED_WON` or `CLOSED_LOST`. Assigned salespeople do not manually patch status; their customer-contact follow-up activity can advance `NEW` leads automatically.

When the status changes, the backend creates a `STATUS_CHANGE` activity with actor, previous status, new status, and optional reason in the lead timeline; the activity is visible in the returned and subsequently fetched `LeadDetailResponse`. Same-status requests return the current detail without creating duplicate activity. Invalid or missing status values return the documented `ApiError` shape with `400`; unauthorized sales or cross-dealership callers receive `403`. The backend also creates unread notification rows for active `SALES`, `MANAGER`, and `ADMIN` users in the dealership who can read the lead, excluding the actor. Online recipients receive the persisted notification over the `lead-status-changed` server-sent event.

If a manager/admin manually closes a lead while a `PENDING` closure request exists, the pending request is resolved during the same status update. A matching requested status becomes `APPROVED`; a different requested status becomes `REJECTED`.

## Closure Requests

Sales users do not call `PATCH /status`. They formally request closure:

```json
{
  "requestedStatus": "CLOSED_LOST",
  "reason": "Customer bought from another dealership."
}
```

`POST /api/v1/leads/{leadId}/closure-requests` accepts only `CLOSED_WON` or `CLOSED_LOST`; `reason` is required and capped at 2000 characters. The lead must be assigned to the salesperson and must not already be closed. The lead status is unchanged when the request is saved as `PENDING`. Duplicate pending requests and closure requests for already closed leads return `409 Conflict`.

Managers/admins decide a pending request:

```json
{
  "decision": "APPROVE",
  "reviewerNote": "Signed order verified."
}
```

`decision` is `APPROVE` or `REJECT`. Approval marks the request `APPROVED`, changes the lead status to the requested closed status, appends a `STATUS_CHANGE` activity, and removes the lead from the pending closure queue. Rejection marks the request `REJECTED`, leaves lead status unchanged, and removes the lead from the pending closure queue.

## Log Activity Lifecycle Rule

`POST /api/v1/leads/{leadId}/activities` accepts `CALL`, `EMAIL`, `SMS`, `NOTE`, and `MEETING`. When an authorized actor logs `CALL`, `EMAIL`, `SMS`, or `MEETING` against a `NEW` lead, the backend automatically changes the lead status to `CONTACTED`, appends a `STATUS_CHANGE` audit activity, and publishes the same realtime/notification status-change evidence used by manual changes. `NOTE` does not imply customer contact. Leads already beyond `NEW`, including closed leads, are not reopened or reset by activity logging.

## Persistent Notifications

```http
GET /api/v1/notifications?unreadOnly=false&page=0&limit=20
PATCH /api/v1/notifications/{notificationId}/read
PATCH /api/v1/notifications/read-all
```

Notification list responses include read and unread rows scoped to the authenticated user. Types are `LEAD_STATUS_CHANGED`, `LEAD_CLOSURE_REQUESTED`, and `LEAD_CLOSURE_DECIDED`:

```json
{
  "items": [
    {
      "type": "LEAD_STATUS_CHANGED",
      "notificationId": "95000000-0000-0000-0000-000000000001",
      "leadId": "70000000-0000-0000-0000-000000000001",
      "actorUserId": "20000000-0000-0000-0000-000000000001",
      "payload": {
        "customerDisplayName": "Sam Taylor",
        "vehicleDisplayName": "2025 BMW i4",
        "previousStatus": "NEW",
        "newStatus": "CONTACTED",
        "actorDisplayName": "Alice Sales"
      },
      "createdAt": "2026-06-05T09:00:00Z",
      "readAt": null,
      "expiresAt": null
    }
  ],
  "page": 0,
  "limit": 20,
  "totalItems": 1,
  "totalPages": 1,
  "hasMore": false,
  "unreadCount": 1
}
```

Unread notifications have `readAt: null` and `expiresAt: null`. Marking one notification or all notifications read sets `readAt` and `expiresAt`; read notifications are retained until `expiresAt`, which is 30 days after `readAt`. Owner checks are enforced on single-notification read requests.

## Live Notification Stream

```http
GET /api/v1/notifications/stream
```

The stream uses the authenticated session cookie and returns `text/event-stream`. The browser is considered online while this SSE connection is open.

Notification event names:

```text
lead-status-changed
lead-closure-requested
lead-closure-decided
```

Event data:

```json
{
  "type": "LEAD_STATUS_CHANGED",
  "notificationId": "95000000-0000-0000-0000-000000000001",
  "leadId": "70000000-0000-0000-0000-000000000001",
  "actorUserId": "20000000-0000-0000-0000-000000000001",
  "payload": {
    "customerDisplayName": "Sam Taylor",
    "vehicleDisplayName": "2025 BMW i4",
    "previousStatus": "NEW",
    "newStatus": "CONTACTED",
    "actorDisplayName": "Alice Sales"
  },
  "createdAt": "2026-06-05T09:00:00Z",
  "readAt": null,
  "expiresAt": null
}
```

## Assign Lead

```json
{
  "assignedToUserId": "20000000-0000-0000-0000-000000000002"
}
```

## Log Activity

```json
{
  "type": "CALL",
  "summary": "Called customer",
  "notes": "Customer asked about availability.",
  "occurredAt": "2026-05-29T09:00:00Z",
  "nextFollowUpAt": "2026-05-30T09:00:00Z",
  "completedFollowUpId": "91000000-0000-0000-0000-000000000001"
}
```

`nextFollowUpAt` creates a new `OPEN` follow-up task linked to the activity. `completedFollowUpId` completes an existing open follow-up while leaving activity timeline evidence. Sending both completes the selected task and schedules the next one. Completing an already completed follow-up returns `409 Conflict`.

## cURL Examples

```bash
curl -H 'Authorization: Bearer user:20000000-0000-0000-0000-000000000001' \
  -H 'X-Request-Id: demo-inbox-1' \
  'http://localhost:8080/api/v1/leads'
```

```bash
curl -X POST \
  -H 'Authorization: Bearer user:20000000-0000-0000-0000-000000000001' \
  -H 'Content-Type: application/json' \
  -H 'X-Request-Id: demo-activity-1' \
  -d '{"type":"CALL","summary":"Called customer","notes":"Customer asked about availability.","occurredAt":"2026-05-29T09:00:00Z"}' \
  'http://localhost:8080/api/v1/leads/70000000-0000-0000-0000-000000000001/activities'
```
