# Business-Level Testing Pack

This pack traces the current technical documentation to executable business evidence for Scenario C. The source of truth is:

- `docs/srs/03-functional-requirements.md`
- `docs/srs/04-use-cases.md`
- `docs/api/rest-contract.md`
- `docs/data/rbac.md`
- `docs/srs/07-non-functional-requirements.md`

## User Stories

### Reviewer Traceability

As a Keyloop reviewer, I want each documented requirement mapped to business and technical evidence so that I can see what was tested and what remains future scope.

Acceptance criteria:

- Given FR-001 through FR-010, when this pack is reviewed, then every functional requirement has a business scenario, REST endpoint, actor, and automated coverage reference.
- Given NFR-001 through NFR-022, when this pack is reviewed, then security, request correlation, logging redaction, architecture boundaries, Datadog observability, Flyway, and build operability have coverage references.
- Given a documented capability is intentionally future scope, when it appears in the matrix, then the pack marks it as future scope rather than implying it is implemented.

### Lead Lifecycle Acceptance

As a sales team, I want website leads to move through creation, assignment, follow-up, and status update so that the API proves the business flow works end to end.

Acceptance criteria:

- Given the website integration submits a valid lead, when the lead is created, then the response has `NEW` status, source/campaign links, customer and vehicle details, and documented defaults.
- Given a manager assigns that lead to a salesperson, when the salesperson opens it, then the active assignment is visible and the salesperson can work the lead.
- Given the salesperson logs a customer-contact follow-up on a `NEW` lead, when lead detail is fetched, then status automatically becomes `CONTACTED` with status-change audit evidence.
- Given the salesperson schedules and completes follow-up work through activity logging, when due queues and detail are fetched, then open/completed follow-up task state matches the activity evidence.
- Given the salesperson logs a note or follows up a closed lead, when lead detail is fetched, then the lead is not automatically reopened or reset.
- Given a manager or admin manually updates status, when lead detail is fetched, then the requested valid status, optional reason, audit row, and notification evidence match the REST contract.
- Given a salesperson attempts a manual status update, when authorization runs, then the API returns `403` and keeps the previous status.

### RBAC And Error Acceptance

As a dealership operator, I want users to see and mutate only permitted leads so that tenant boundaries and role responsibilities are enforced.

Acceptance criteria:

- Given a salesperson calls the inbox, when they have assigned leads, then only their assigned dealership-visible leads are returned.
- Given a manager calls the inbox, when dealership leads exist, then all dealership leads are returned.
- Given an invalid request body, invalid enum, invalid query value, forbidden access, or invalid assignment target, when the API rejects it, then the response includes `requestId`.

## Traceability Matrix

| Requirement | Business scenario | Actor | Endpoint or component | Automated evidence |
|---|---|---|---|---|
| FR-001 Lead Inbox | Assigned salesperson and dealership manager inbox visibility; filtered inbox contract; last activity, next follow-up, and due follow-up queue fields | Sales, Manager | `GET /api/v1/leads` | `givenAssignedLeadWhenSalespersonRequestsInboxThenLeadIsReturned`, `givenDealershipLeadWhenManagerRequestsInboxThenAllDealershipLeadsAreReturned`, `givenLeadActivitiesWhenInboxLoadedThenLastActivityAndNextFollowUpAreReturned`, `givenOpenFollowUpDueWhenInboxFilteredThenLeadIsReturnedAndSummaryCountMatches`, `givenSalespersonRequestsDueFollowUpsWhenLeadIsNotAssignedThenLeadIsNotReturned`, `givenInboxFiltersWhenAppliedThenPagedResponseMatchesRestContract`, `shouldReturnAssignedLeadsWhenSalespersonRequestsInbox`, `shouldReturnDealershipLeadsWhenManagerRequestsInbox`, `shouldFilterDueFollowUpsWhenDueFilterRequested` |
| FR-002 Lead Detail And Activity Timeline | Authorized detail includes aggregate, chronological activities, open/completed follow-ups, status-change audit rows, and cross-dealership denial includes `requestId` | Sales, Manager | `GET /api/v1/leads/{leadId}` | `givenLeadWithActivitiesWhenDetailsRequestedThenActivitiesAreChronological`, `givenActivityWithNextFollowUpWhenPostedThenOpenFollowUpIsReturnedInLeadDetail`, `givenStatusChangeActivityWhenDetailFetchedThenPreviousAndNewStatusAreReturned`, `givenUnauthorizedUserWhenAccessingOtherDealershipLeadThenForbiddenReturnedWithRequestId`, `shouldOrderActivitiesChronologicallyWhenLeadDetailsRequested`, `shouldMapStatusChangeFieldsWhenActivityResponseBuilt`, `shouldRejectLeadAccessWhenUserOutsideDealership` |
| FR-003 Follow-Up Activity Logging | Valid activity persists and appears in detail; next follow-up creates an open task; completion requires activity evidence; contact activity advances only `NEW` leads to `CONTACTED`; notes and existing statuses do not restart lifecycle; invalid activity returns `400` and duplicate completion returns `409` | Sales, Manager, Admin | `POST /api/v1/leads/{leadId}/activities` | `givenValidActivityWhenPostedThenActivityIsPersistedAndVisibleInDetails`, `givenOpenFollowUpWhenCompletedByLoggedActivityThenTaskIsCompletedAndTimelineContainsActivity`, `givenOpenFollowUpWhenCompletedWithNextFollowUpThenOldTaskIsCompletedAndNewTaskIsOpen`, `givenNewAssignedLeadWhenSalespersonLogsCallThenStatusAutomaticallyBecomesContacted`, `givenNewAssignedLeadWhenSalespersonLogsNoteThenStatusRemainsNew`, `givenClosedLeadWhenFollowUpActivityPostedThenStatusIsNotReopened`, `givenInvalidActivityWhenPostedThenBadRequestReturnedWithRequestId`, `givenInvalidRequestsWhenValidationRunsThenBadRequestContainsRequestId`, `shouldPersistActivityAndTouchLeadWhenValidActivityLogged`, `shouldCreateOpenFollowUpWhenActivitySchedulesNextFollowUp`, `shouldCompleteOpenFollowUpWhenActivityReferencesFollowUp`, `shouldCreateNewOpenFollowUpWhenCompletingFollowUpSchedulesNextFollowUp`, `shouldRejectFollowUpCompletionWhenFollowUpAlreadyCompleted`, `shouldUpdateLeadStatusWhenContactActivityLoggedForNewLead`, `shouldAdvanceNewLeadToContactedWhenCustomerContactActivityLogged`, `shouldKeepNewLeadStatusWhenNoteActivityLogged`, `shouldPreserveExistingPipelineStatusWhenFollowUpActivityLogged` |
| FR-004 Lead Assignment And Reassignment | Manager reassigns lead; salesperson assignment attempt denied; invalid target rejected | Manager, Admin, Sales | `PATCH /api/v1/leads/{leadId}/assignment` | `givenManagerAssignsLeadWhenLeadAlreadyAssignedThenPreviousAssignmentIsClosedAndNewAssignmentIsActive`, `givenSalespersonAttemptsAssignmentWhenAuthorizationRunsThenForbiddenReturned`, `givenInvalidAssignmentTargetWhenManagerAssignsLeadThenBadRequestReturnedWithRequestId`, `shouldCreateAssignmentHistoryWhenManagerAssignsLead`, `shouldRejectAssignmentWhenAssigneeIsInactiveOutsideDealershipOrMissing`, `shouldRejectAssignmentWhenAssigneeIsNotSales` |
| FR-005 Website Lead Creation | Website lead creates CRM aggregate, reuses matching customer, and applies defaults | Website Integration, Manager, Admin | `POST /api/v1/leads` | `givenIncomingWebsiteLeadWhenCreatedThenCustomerVehicleCampaignSourceAreLinked`, `givenBusinessLeadLifecycleWhenWebsiteLeadIsCreatedAssignedWorkedAndStatusUpdatedThenResponsesMatchTechnicalDocs`, `shouldReuseExistingCustomerWhenEmailMatchesWithinDealership`, `shouldDefaultPriorityAndReceivedAtWhenCreateLeadOmitsOptionalValues`, `shouldRejectLeadCreationWhenCallerCannotCreateWebsiteLead`, `shouldRejectCrossDealershipCampaignWhenCreatingLead` |
| FR-006 Lead Status Update | Manager/admin manually updates, corrects, closes, or reopens lead status; status changes create timeline audit rows; same-status updates avoid duplicate audit noise; salesperson manual status updates are forbidden | Manager, Admin, Sales | `PATCH /api/v1/leads/{leadId}/status` | `givenDealershipLeadWhenManagerPatchesStatusThenStatusIsUpdated`, `givenAuthorizedStatusUpdateWhenLeadDetailFetchedThenStatusActivityAppearsInTimeline`, `givenClosedStatusUpdateWhenLeadDetailFetchedThenClosureActivityAppearsInTimeline`, `givenInvalidStatusUpdateWhenValidationFailsThenNoStatusActivityIsCreated`, `givenManagerReopensClosedLeadWhenStatusPatchedThenStatusIsUpdated`, `givenAssignedLeadWhenSalespersonPatchesStatusThenForbiddenReturned`, `givenActiveLeadWhenStatusChangesToClosedLostThenLeadIsClosedLost`, `givenSameStatusWhenStatusUpdateRunsThenNoDuplicateStatusActivityIsCreated`, `givenUnauthorizedUserWhenStatusUpdateRunsThenForbiddenReturnedAndTimelineUnchanged`, `givenBusinessLeadLifecycleWhenWebsiteLeadIsCreatedAssignedWorkedAndStatusUpdatedThenResponsesMatchTechnicalDocs`, `givenInvalidRequestsWhenValidationRunsThenBadRequestContainsRequestId`, `shouldPersistStatusActivityWhenStatusIsUpdated`, `shouldNotPersistStatusActivityWhenStatusUpdateIsForbidden`, `shouldIncludePreviousAndNewStatusWhenStatusActivityIsCreated`, `shouldCreateStatusChangeActivityWhenStatusChanges`, `shouldSkipStatusChangeActivityWhenStatusIsUnchanged`, `shouldRejectStatusChangeWhenUserCannotUpdateLead`, `shouldRejectStatusUpdateWhenSalespersonRequestsManualStatusChange`, `shouldAllowStatusUpdateWhenManagerOrAdminRequestsManualStatusChange` |
| FR-010 Lead Closure Requests | Sales requests closure with required reason; managers/admins see pending queue, approve/reject, and only approval changes official status with status-change audit evidence | Sales, Manager, Admin | `POST /api/v1/leads/{leadId}/closure-requests`, `PATCH /api/v1/leads/{leadId}/closure-requests/{requestId}`, `GET /api/v1/leads?closurePending=true` | `givenAssignedLeadWhenSalespersonRequestsClosureThenPendingRequestIsVisibleToManager`, `givenPendingClosureRequestWhenManagerApprovesThenLeadStatusIsClosed`, `givenPendingClosureRequestWhenManagerRejectsThenLeadStatusIsUnchanged`, `givenPendingClosureRequestWhenDashboardFilteredThenLeadIsReturned`, `givenSalespersonRequestsClosureForClosedLeadThenConflictReturned`, `givenDuplicateClosureRequestWhenSubmittedThenConflictReturned`, `shouldCreatePendingClosureRequestWhenSalespersonRequestsClosedStatus`, `shouldRejectClosureRequestWhenLeadAlreadyHasPendingRequest`, `shouldApproveClosureRequestWhenManagerApproves`, `shouldRejectClosureRequestWhenManagerRejects`, `shouldNotifyManagersWhenClosureRequested`, `shouldNotifyRequesterWhenClosureDecided`, `shouldRenderRequestCloseForSalesperson`, `shouldNotRenderManualStatusChangeForSalesperson`, `shouldRenderPendingClosureCardForManager`, `shouldCallApproveClosureRequestWhenManagerApproves`, `shouldCallRejectClosureRequestWhenManagerRejects`, `shouldFilterDashboardWhenPendingClosureSummaryClicked` |
| FR-007 Email And Password Login | Active staff signs in, invalid credentials are rejected, website integration cannot sign in, session writes require CSRF | Staff, Website Integration | `/api/v1/auth/*` | `givenValidCredentialsWhenLoginThenSessionCanAccessCurrentUser`, `givenInvalidCredentialsWhenLoginThenUnauthorizedReturned`, `givenSessionCookieWhenMutatingLeadWithoutCsrfThenForbiddenReturned`, `givenSessionCookieAndCsrfWhenMutatingLeadThenRequestSucceeds`, `shouldAuthenticateStaffUserWhenCredentialsAreValid`, `shouldRejectLoginWhenPasswordIsInvalid`, `shouldRejectWebsiteIntegrationLoginWhenCredentialsAreValid` |
| FR-008 Admin Staff Account Creation | Admin creates sales/manager accounts; sales users cannot create users; duplicate and disallowed role requests fail | Admin, Sales | `POST /api/v1/users` | `givenAdminSessionWhenCreatingSalesUserThenUserCanLogin`, `givenSalesSessionWhenCreatingUserThenForbiddenReturned`, `shouldCreateSalesUserWhenAdminRequestsValidStaffAccount`, `shouldRejectStaffCreationWhenRoleIsNotAllowed`, `shouldRejectStaffCreationWhenEmailAlreadyExists` |
| FR-009 Persistent Lead Status Notifications | Status changes create persisted unread rows for eligible staff; read actions set retention fields; owner checks prevent cross-user updates; cleanup deletes expired read rows | Sales, Manager, Admin | `GET /api/v1/notifications`, `PATCH /api/v1/notifications/{notificationId}/read`, `PATCH /api/v1/notifications/read-all`, `GET /api/v1/notifications/stream` | `givenEligibleOfflineUserWhenStatusChangesThenUnreadNotificationIsPersisted`, `givenNotificationOwnerWhenMarkReadThenReadAtAndExpiresAtAreReturned`, `givenDifferentUserWhenMarkReadThenNotificationIsNotModified`, `givenUnreadNotificationsWhenMarkAllReadThenUnreadCountIsZero`, `givenReadNotificationOlderThanThirtyDaysWhenCleanupRunsThenNotificationIsDeleted`, `shouldCreateUnreadNotificationsForEligibleUsersWhenStatusChanges`, `shouldExcludeActorWhenStatusChanges`, `shouldSetReadAtAndExpiresAtWhenNotificationIsMarkedRead`, `shouldMarkAllUnreadNotificationsReadWhenUserRequestsBulkRead`, `shouldDeleteReadNotificationsWhenRetentionWindowHasExpired` |
| RBAC | Role permissions match dealership and assignment rules | Website Integration, Sales, Manager, Admin | Lead access policy | `DefaultLeadAccessPolicyTest`, lead API authorization scenarios |
| Request correlation | Provided request IDs are echoed; missing IDs are generated; error bodies carry `requestId`; Datadog trace headers do not break request id behavior | All callers | `RequestLoggingFilter`, `GlobalExceptionHandler` | `givenRequestIdHeaderWhenCallingApiThenResponseEchoesRequestId`, `givenRequestWithoutRequestIdWhenCallingApiThenGeneratedRequestIdIsEchoed`, `givenDatadogTraceHeadersWhenCallingApiThenRequestIdIsStillEchoed`, error-path integration tests |
| Logging redaction | Request logging does not expose tokens, email, phone, messages, or notes in query strings, including structured JSON request logs | Operators | `LogRedactor`, structured logging | `shouldRedactSensitiveQueryValuesWhenRequestLogged`, `shouldRedactBearerTokenEmailPhoneAndNotesWhenRequestLogged`, `shouldRedactSensitiveValuesWhenJsonRequestLogsAreWritten` |
| Datadog observability | Backend health survives missing Datadog env; CORS allows Datadog RUM trace headers; frontend RUM is optional and keeps auth working; Docker Agent reads `DD_API_KEY` and `DD_SITE` from root `.env`; Java agent injects log/trace fields | Operators, Reviewers | Datadog RUM, Datadog Agent, CORS, Java Agent | `givenDatadogEnvMissingWhenBackendStartsThenApplicationStillServesHealth`, `shouldAllowDatadogTraceHeadersWhenCorsConfigurationIsBuilt`, `givenDatadogTraceHeadersWhenCorsPreflightRunsThenHeadersAreAllowed`, `shouldInitializeRumWhenDatadogConfigExists`, `shouldSkipRumWhenDatadogConfigMissing`, `givenDatadogRumConfiguredWhenDashboardLoadsThenAuthFlowStillWorks`, Docker smoke evidence |
| Maintainability | Controllers depend on service interfaces; services depend on ports; application layer avoids API/infrastructure imports | Engineers | Package boundaries | `PackageBoundaryTest` |
| Data integrity and operability | Flyway schema validates, one active assignment is enforced, tests and jar build run locally | Engineers, Reviewers | Flyway, Testcontainers, Gradle | `./gradlew test`, `./gradlew bootJar` |
| Admin user management | Admin-only staff account creation is implemented through the API and dashboard | Admin | `POST /api/v1/users`, frontend create-account dialog | Backend integration/unit tests and frontend auth tests |

## Manual Acceptance Walkthrough

Run with the local profile after PostgreSQL starts:

```bash
./gradlew startTestEnvironment
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

1. Website lead creation
   - Given `Website Integration` uses `Authorization: Bearer user:20000000-0000-0000-0000-000000000006`, when it posts a valid `POST /api/v1/leads` request, then the response contains a `NEW` lead with customer, vehicle, source, optional campaign, `NORMAL` default priority when omitted, and an echoed or generated `X-Request-Id`.

2. Manager assignment
   - Given `Mia Manager` uses `Authorization: Bearer user:20000000-0000-0000-0000-000000000003`, when she patches `/api/v1/leads/{leadId}/assignment` with Bob's salesperson ID, then the returned active assignment belongs to Bob and has no `endedAt`.

3. Sales follow-up
   - Given Bob uses `Authorization: Bearer user:20000000-0000-0000-0000-000000000002`, when he fetches detail, posts an `EMAIL` activity with `nextFollowUpAt`, filters `GET /api/v1/leads?followUpDue=true`, and later completes the follow-up by logging a call with `completedFollowUpId`, then detail shows Bob's active assignment, status automatically moved from `NEW` to `CONTACTED`, a `STATUS_CHANGE` audit row, open/completed follow-up task state, and the activities in the timeline.

4. Closure request and manager review
   - Given Bob wants to close the lead, when he submits `POST /api/v1/leads/{leadId}/closure-requests` with `CLOSED_WON` or `CLOSED_LOST` and a reason, then the official lead status is unchanged and Mia sees the pending request in dashboard summary, `closurePending=true` inbox filter, lead detail, and notifications.
   - Given Mia approves the request, when the review endpoint completes, then the request is `APPROVED`, the lead status becomes the requested closed status, and the timeline contains a `STATUS_CHANGE` activity. Given Mia rejects instead, then the request is `REJECTED` and the lead status is unchanged.

5. Persistent notifications
   - Given an eligible manager was offline when Bob's contact activity changed status, when the manager calls `GET /api/v1/notifications?unreadOnly=false&page=0&limit=20`, then the unread notification appears with customer, vehicle, actor, and status transition payload.
   - Given the manager marks one notification read or marks all read, when the read endpoint succeeds, then unread count is zero and read rows have `readAt` and `expiresAt`.

6. RBAC and validation failures
   - Given Eve from another dealership requests a North dealership lead, when she calls lead detail, then the response is `403` and includes `requestId`.
   - Given a salesperson attempts assignment or manual status update, or a manager assigns to a non-sales user, when the API handles the request, then the response is `403` or `400` respectively with `requestId`.
   - Given invalid JSON enum values or invalid query enum values are submitted, when the API rejects them, then it returns the documented `ApiError` shape with `requestId`.

Stop local infrastructure after the walkthrough:

```bash
./gradlew stopTestEnvironment
```

## Backend Logic Change Diagram

```mermaid
flowchart TD
    PreviousErrors["Modified: invalid JSON or query enum could use Spring default error body instead of documented ApiError"]:::modified
    PreviousRedaction["Modified: query redaction covered tokens, email, and phone, but not note/message key names"]:::modified
    Removed["Removed logic: none"]:::removed
    ErrorHandlers["Added: explicit ApiError handlers for invalid request body and type mismatch"]:::added
    RedactionKeys["Added: inquiry, message, note, and notes key redaction"]:::added
    BusinessTests["Added: business lifecycle, filters, RBAC, request-id, defaults, and assignment tests"]:::added

    PreviousErrors --> ErrorHandlers --> BusinessTests
    PreviousRedaction --> RedactionKeys --> BusinessTests
    Removed -. no-op .-> BusinessTests

    classDef removed fill:#ffd6d6,stroke:#b42318,color:#7a271a
    classDef added fill:#dff7df,stroke:#027a48,color:#054f31
    classDef modified fill:#fff3cd,stroke:#b54708,color:#7a2e0e
```

## Follow-Up Driven Status Lifecycle Diagram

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

    classDef removed fill:#ffd6d6,stroke:#b42318,color:#7a271a
    classDef added fill:#dff7df,stroke:#027a48,color:#054f31
    classDef modified fill:#fff3cd,stroke:#b54708,color:#7a2e0e
```

## Sales Closure Request Review Diagram

```mermaid
flowchart LR
    Sales["Sales requests CLOSED_WON/CLOSED_LOST"]:::added
    Request["New: lead_closure_requests PENDING"]:::added
    Queue["New: manager pending-closure queue"]:::added
    Approve["Modified: approval changes official status and appends STATUS_CHANGE"]:::modified
    Reject["Added: rejection leaves official status unchanged"]:::added
    OldNote["Previous: manager inferred closure from notes"]:::removed
    ManualClose["Modified: manual manager close resolves pending request"]:::modified

    OldNote --> Queue
    Sales --> Request --> Queue
    Queue --> Approve
    Queue --> Reject
    ManualClose --> Request

    classDef removed fill:#ffd6d6,stroke:#b42318,color:#7a271a
    classDef added fill:#dff7df,stroke:#027a48,color:#054f31
    classDef modified fill:#fff3cd,stroke:#b54708,color:#7a2e0e
```

## Status Activity Traceability Diagram

```mermaid
flowchart TD
    Previous["Modified: status changes previously lacked consistent timeline evidence"]:::modified
    Removed["Removed: status updates without activity timeline evidence"]:::removed
    StatusRequest["Added: PATCH /status accepts optional reason"]:::added
    Service["Modified: manual and automatic status changes compare previous to new status"]:::modified
    Noop["Added: same-status request returns detail without duplicate status activity"]:::added
    Audit["Added: STATUS_CHANGE lead_activity with actor, previousStatus, newStatus, and reason"]:::added
    Sheet["Modified: lead sheet/table shows status, last activity, and next follow-up evidence"]:::modified

    Previous --> StatusRequest --> Service
    Service --> Noop
    Service --> Audit --> Sheet
    Removed --> Audit

    classDef removed fill:#ffd6d6,stroke:#b42318,color:#7a271a
    classDef added fill:#dff7df,stroke:#027a48,color:#054f31
    classDef modified fill:#fff3cd,stroke:#b54708,color:#7a2e0e
```

## Follow-Up Task Workflow Diagram

```mermaid
flowchart TD
    PreviousActivity["Modified: next_follow_up_at on activity was only timeline metadata"]:::modified
    PreviousDue["Modified: dashboard due count scanned historical activity timestamps"]:::modified
    Removed["Removed: due logic based only on lead_activities.next_follow_up_at"]:::removed
    Schedule["Added: activity logging with nextFollowUpAt creates OPEN lead_follow_ups"]:::added
    DueQueue["Added: followUpDue inbox filter and dashboard count use OPEN tasks due now"]:::added
    Complete["Added: completedFollowUpId completes an OPEN task through logged activity evidence"]:::added
    Frontend["Added: summary-card clickthrough, due checkbox, follow-up list, scheduling, and completion UI"]:::added

    PreviousActivity --> Schedule --> DueQueue --> Frontend
    PreviousDue --> DueQueue
    Schedule --> Complete --> Frontend
    Removed -. replaced by .-> DueQueue

    classDef removed fill:#ffd6d6,stroke:#b42318,color:#7a271a
    classDef added fill:#dff7df,stroke:#027a48,color:#054f31
    classDef modified fill:#fff3cd,stroke:#b54708,color:#7a2e0e
```

## Evidence Commands

```bash
./gradlew test
./gradlew bootJar
npm test -- --run
npm run build
npm run lint
git diff --check
```

## Datadog Docker Observability Smoke

The observability profile was smoke-tested with the workspace root `.env` populated for Datadog. The smoke avoids printing secrets, validates that `DD_API_KEY` belongs to the configured `DD_SITE`, starts PostgreSQL, Redis, and the Datadog Agent, runs the backend Docker image with `dd-java-agent`, sends API traffic with Datadog RUM trace headers, and checks Agent status.

Expected evidence:

- Datadog validation API returns `{"valid":true}` for the configured `DD_SITE`.
- `docker compose --profile observability up -d postgres redis datadog-agent` keeps PostgreSQL and Redis healthy and starts the Agent with `DD_SITE` from `../.env`.
- The API container returns `UP` from `/actuator/health` and returns `200` for `/api/v1/leads` with `X-Request-Id` and Datadog trace headers.
- API JSON logs contain `request_id`, `dd.trace_id`, `dd.span_id`, `dd.service`, `dd.env`, and `dd.version` without duplicate-field appender failures.
- `docker exec datadog-agent agent status` shows APM running and traces/spans received from `keyloop-lead-management-api`.

Use this smoke only when validating Datadog with a real account; ordinary docs alignment does not require exposing or printing the Datadog API key.
