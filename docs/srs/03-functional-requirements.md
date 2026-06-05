# 03 - Functional Requirements

## FR-001 Lead Inbox

The system shall expose a paged lead inbox at `GET /api/v1/leads`.

Acceptance criteria:

- Given authenticated salesperson A has assigned leads, when they call `GET /api/v1/leads`, then only dealership-visible assigned leads are returned by default.
- Given a manager has dealership leads, when they call `GET /api/v1/leads`, then all leads for that dealership are returned.
- Given filters are provided for status, source, campaign, assigned user, due follow-up, pending closure request, or search text, when the inbox endpoint is called, then the paged response reflects those filters.

## FR-002 Lead Detail And Activity Timeline

The system shall expose complete lead details at `GET /api/v1/leads/{leadId}`.

Acceptance criteria:

- Given a lead exists with customer, vehicle, source, campaign, assignment, activities, follow-up tasks, and a pending closure request, when an authorized user calls `GET /api/v1/leads/{leadId}`, then the response contains all lead details, pending closure request data, follow-ups with open tasks first, and a chronological activity log.
- Given activities share the same `occurred_at`, when the detail response is built, then activities are ordered by `occurred_at` then `created_at`.
- Given a user from another dealership requests the lead, when authorization is checked, then the API returns `403` with `requestId`.

## FR-003 Follow-Up Activity Logging

The system shall persist follow-up activities at `POST /api/v1/leads/{leadId}/activities`.

Acceptance criteria:

- Given an authorized user submits a valid activity, when `POST /api/v1/leads/{leadId}/activities` is called, then a new activity is persisted with actor, type, summary, notes, timestamps, and optional next follow-up date.
- Given an authorized user submits `nextFollowUpAt`, when the activity is logged, then an `OPEN` follow-up task is created from that activity.
- Given an authorized user submits `completedFollowUpId`, when the activity is logged, then that open follow-up is completed with the activity as evidence.
- Given a completed follow-up is submitted again, when validation runs, then the API returns `409`.
- Given an assigned `NEW` lead receives a `CALL`, `EMAIL`, `SMS`, or `MEETING` activity, when the activity is logged, then the lead status automatically advances to `CONTACTED`.
- Given an assigned `NEW` lead receives a `NOTE` activity, when the activity is logged, then the lead remains `NEW`.
- Given a lead is already `CONTACTED`, `QUALIFIED`, `APPOINTMENT_SET`, `CLOSED_WON`, or `CLOSED_LOST`, when any activity is logged, then the lead status is not automatically changed.
- Given an invalid activity type or blank summary is submitted, when validation runs, then the API returns `400` with a validation error and `requestId`.
- Given the activity is created, when the lead detail is fetched, then the activity appears in chronological order.
- Given a lead status changes, when the lead detail is fetched, then the timeline includes a `STATUS_CHANGE` activity with actor, previous status, new status, and optional reason.

## FR-004 Lead Assignment And Reassignment

The system shall allow managers and admins to assign or reassign leads at `PATCH /api/v1/leads/{leadId}/assignment`.

Acceptance criteria:

- Given a manager assigns an unassigned lead, when `PATCH /api/v1/leads/{leadId}/assignment` is called, then the active assignment row is created.
- Given a lead already has an active assignment, when a manager reassigns it, then the previous assignment is closed with `ended_at` and the new assignment becomes active.
- Given a salesperson attempts to assign a lead, when authorization runs, then the API returns `403`.

## FR-005 Website Lead Creation

The system shall allow website integration, managers, and admins to create leads at `POST /api/v1/leads`.

Acceptance criteria:

- Given a valid website lead request contains customer, vehicle, source, optional campaign, priority, inquiry message, and received timestamp, when the lead is created, then a `NEW` lead is persisted and returned.
- Given the request contains an existing customer email in the same dealership, when the lead is created, then the existing customer profile is reused.
- Given the request omits priority or received timestamp, when the lead is created, then priority defaults to `NORMAL` and received timestamp defaults to the application timestamp.

## FR-006 Lead Status Update

The system shall allow managers and admins to manually update lead status at `PATCH /api/v1/leads/{leadId}/status`.

Acceptance criteria:

- Given a manager or admin can update a dealership lead, when any valid `LeadStatus` is submitted, then the lead status changes, `updated_at` is touched, and a `STATUS_CHANGE` activity appears in the lead detail timeline.
- Given a manager or admin intentionally reopens or corrects a closed lead, when a valid non-closed status is submitted, then the explicit manual change is allowed.
- Given a manager or admin manually closes a lead while a pending closure request exists, when the requested status matches the manual status, then the pending request is marked `APPROVED`; when it differs, then the pending request is marked `REJECTED`.
- Given the submitted status is the current status, when the update runs, then no duplicate status-change activity is created.
- Given an assigned salesperson submits a manual status update, when authorization runs, then the API returns `403`.
- Given the submitted status is invalid or missing, when validation runs, then the API returns `400`.
- Given the user is not authorized for the lead, when authorization runs, then the API returns `403`.

## FR-010 Lead Closure Requests

The system shall allow salespeople to request lead closure at `POST /api/v1/leads/{leadId}/closure-requests` and managers/admins to decide requests at `PATCH /api/v1/leads/{leadId}/closure-requests/{requestId}`.

Acceptance criteria:

- Given an assigned non-closed lead, when sales submits a closure request for `CLOSED_WON` or `CLOSED_LOST` with a reason, then the request is saved as `PENDING` and the lead status is unchanged.
- Given a lead already has a pending closure request, when sales submits another closure request, then the API returns `409`.
- Given a closed lead, when sales submits a closure request, then the API returns `409`.
- Given pending closure requests exist in a manager's dealership, when the dashboard loads, then the dashboard summary includes `closureRequestsPending` and `GET /api/v1/leads?closurePending=true` returns those leads.
- Given a pending closure request exists, when lead detail is opened, then requested status, reason, requester, and requested time are visible.
- Given a manager or admin approves a closure request, when the decision completes, then the request becomes `APPROVED`, the lead status becomes the requested closed status, and a `STATUS_CHANGE` activity is appended.
- Given a manager or admin rejects a closure request, when the decision completes, then the request becomes `REJECTED` and the lead status is unchanged.
- Given a closure request or decision is saved, when notifications are created, then `LEAD_CLOSURE_REQUESTED` goes to eligible managers/admins and `LEAD_CLOSURE_DECIDED` goes to the requester.

## FR-007 Email And Password Login

The system shall allow active staff users to authenticate with email and password.

Acceptance criteria:

- Given a seeded active staff user exists, when they submit valid credentials, then a session is created and `/api/v1/me` returns that user.
- Given invalid credentials are submitted, when login runs, then the API returns `401` without revealing whether the email or password was wrong.
- Given a `WEBSITE_INTEGRATION` user submits credentials, when login runs, then the API returns `401`.
- Given a session-authenticated mutating request omits CSRF, when security runs, then the API returns `403`.

## FR-008 Admin Staff Account Creation

The system shall allow admins to create active sales and manager accounts for their dealership.

Acceptance criteria:

- Given an admin submits valid staff account data, when `POST /api/v1/users` is called, then a new active user is persisted and returned.
- Given a non-admin submits staff account data, when authorization runs, then the API returns `403`.
- Given the role is not `SALES` or `MANAGER`, when validation runs, then the API returns `400`.
- Given the email already exists, when account creation runs, then the API returns `409`.

## FR-009 Persistent Lead Notifications

The system shall persist lead notifications with read/unread state.

Acceptance criteria:

- Given a lead status changes, when the actor saves the new status, then unread notifications are created for active eligible staff who can read the lead, excluding the actor.
- Given a closure request is submitted, when the request is saved, then unread `LEAD_CLOSURE_REQUESTED` notifications are created for active managers/admins who can read the lead.
- Given a closure request is approved or rejected, when the decision is saved, then an unread `LEAD_CLOSURE_DECIDED` notification is created for the requester.
- Given an eligible user was offline, when they open the app later, then unread notifications appear in the notification menu.
- Given a user reads one notification or marks all notifications read, when the action succeeds, then `read_at` and `expires_at` are set and unread count reflects the change.
- Given a read notification reaches its retention cutoff, when scheduled cleanup runs, then the row is deleted.
- Given another user owns a notification, when the current user tries to mark it read by ID, then the API does not modify it.
