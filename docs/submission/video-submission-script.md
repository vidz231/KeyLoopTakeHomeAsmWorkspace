# Video Submission Script

Target length: 8 to 9 minutes.

Project: Keyloop Scenario C - Sales Lead Management Tool.

Audience: Keyloop technical reviewers.

Primary demo account: `mia.manager@example.com` / `KeyloopDemo!2026`.

Backup demo account: `andy.admin@example.com` / `KeyloopDemo!2026`.

## Recording Setup

Open these before recording:

- App: `http://localhost:5173`
- Root README: `README.md`
- Architecture: `docs/architecture/high-level-architecture.md`
- Testing evidence: `docs/testing/business-level-testing.md`
- Optional API contract: `docs/api/rest-contract.md`

Start the app:

```bash
cd backend
./gradlew startTestEnvironment
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

```bash
cd frontend
npm install
npm run dev
```

## Timestamped Talk Track

### 0:00-0:40 - Introduction

Show: `README.md` title and layout.

Say:

"Hi, my name is [your name]. For this Keyloop technical assessment, I chose Scenario C: the Sales Lead Management Tool. I built a full-stack CRM-style application for dealership lead operations. The system helps salespeople, managers, and admins handle website leads, assign ownership, track follow-ups, request or approve closure, and keep the dashboard updated."

### 0:40-1:25 - Chosen Scenario And Business Problem

Show: README "Demo Flow" or `docs/srs/04-use-cases.md`.

Say:

"The core business problem is lead ownership and visibility. Salespeople should work only the leads assigned to them, while managers and admins need dealership-level visibility. The system supports lead inbox, lead detail, assignment and reassignment, follow-up activity logging, automatic contact-status movement, closure requests, persistent notifications, and admin staff account creation."

"I treated the project as a reviewer-ready submission, so I included both the working application and documentation that connects requirements, use cases, API contracts, data rules, and testing evidence."

### 1:25-2:45 - System Design Walkthrough

Show: `docs/architecture/high-level-architecture.md`.

Say:

"At a high level, the frontend is a React and Vite dashboard. The backend is a Spring Boot API. PostgreSQL stores durable CRM data through Flyway migrations, and Redis supports realtime Pub/Sub and online-user presence for notification and lead-event delivery."

"The system also has optional Datadog telemetry. The frontend can send RUM events when configured, and the backend can run with the Datadog Java Agent and local Datadog Agent. These are optional for local review, so the app still runs when telemetry values are absent."

"For request flow, the dashboard calls the Spring Boot API with `X-Request-Id`. The backend handles session authentication, CSRF protection, RBAC, controller validation, application use cases, domain rules, persistence adapters, and structured request/error responses."

### 2:45-4:00 - Implementation Highlights

Show: architecture doc, package-boundary doc, or briefly show the backend/frontend folders.

Say:

"The most important implementation choice is the package boundary. Controllers stay as HTTP adapters. Application services own transactions, RBAC decisions, status behavior, closure-request behavior, notification behavior, and service-level logging. Those services depend on interfaces and ports rather than repository implementation details."

"On the frontend, the app is split into layout, auth, lead features, services, hooks, and shared UI components. The dashboard supports summary cards, filters, lead selection, detail view, follow-up activity, closure-request review, notification inbox, and realtime updates."

"The API contract is consistent. Successful responses use an envelope, errors include a `requestId`, and the local profile still supports bearer-token API demos while production disables that shortcut."

### 4:00-5:25 - AI Collaboration Story

Show: testing evidence or docs index.

Say:

"I used AI as a pair-engineering assistant, not as an autopilot. My workflow was to make it inspect the actual repository, propose a plan with acceptance criteria, and then implement against the real code and tests. I was strict about not silently reducing scope. When the plan called for backend behavior, frontend behavior, docs, and tests, I expected all of those pieces to stay aligned."

"AI was most useful for keeping the project coherent across layers. It helped map requirements to tests, update stale documentation after the frontend became real, generate reviewer-friendly docs, and catch regression risks around RBAC, request IDs, CSRF, and frontend demo flow."

"The key lesson is that AI works best when it is constrained by real code, exact acceptance criteria, and verification. I still had to make the engineering decisions, review the output, and run the tests."

### 5:25-7:35 - Application Demo

Show: `http://localhost:5173`.

Say while demonstrating:

"First, I sign in as Mia Manager. After login, the dashboard loads summary counts, the lead inbox, filters, and the notification menu."

Demonstrate:

1. Login as Mia Manager.
2. Open the lead inbox and point out filters, summary counts, and notification menu.
3. Select a lead and show customer, vehicle, source/campaign, assignment, status, follow-up state, and activity timeline.
4. Assign or reassign the lead to a salesperson.
5. Log or point to a follow-up activity and show how it appears in the timeline.
6. Show the pending closure-review flow if demo data has a pending request.
7. If time permits, switch to Andy Admin and show the create-account action.

Say:

"This demo shows the lead lifecycle from manager visibility through assignment, salesperson follow-up, status evidence, and manager-level review. The important part is that the UI is backed by the same REST API and RBAC rules documented in the SRS and API contract."

### 7:35-8:20 - Testing And Quality Evidence

Show: `docs/testing/business-level-testing.md`.

Say:

"The testing pack ties business requirements to automated evidence. It covers lead inbox, lead detail, follow-up logging, assignment, lead creation, status changes, closure requests, login, admin account creation, persistent notifications, RBAC, request correlation, logging redaction, Datadog configuration, package boundaries, Flyway, and build operability."

"The main verification commands are backend Gradle tests and Docker build, plus frontend unit tests, production build, and Playwright end-to-end tests. GitHub Actions runs those checks on pull requests to main."

### 8:20-8:55 - Lessons And Challenges

Show: app or README.

Say:

"The biggest challenge was keeping a full-stack scope consistent. Authentication, CSRF, RBAC, realtime events, persistent notifications, closure workflow, frontend state, database rules, and documentation all had to agree."

"I learned that clean architecture and interfaces make the code easier to test and evolve. I also learned that documentation is not separate from implementation in a take-home project. It is part of how the reviewer understands the system."

### 8:55-9:05 - Closing

Say:

"That is my Keyloop Scenario C submission. Thank you for reviewing my project."

## Shorter 5 Minute Cut

If the recording is running long, remove these parts first:

1. Skip the optional Datadog details and say only that telemetry is optional.
2. Show only one lead lifecycle path in the demo.
3. Mention admin account creation without switching accounts.
4. Summarize the testing matrix instead of reading multiple requirement names.

## Final Pre-Recording Checklist

- The backend is running on `http://localhost:8080`.
- The frontend is running on `http://localhost:5173`.
- The browser is signed out before recording starts.
- Demo data is ready for manager login.
- Keep the AI collaboration section between 1 and 2 minutes.
- Keep the live demo under 2 minutes and 30 seconds.
