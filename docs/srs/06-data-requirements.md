# 06 - Data Requirements

## Data Model

The service uses a normalized dealership-scoped CRM model.

- [ERD](../data/erd.md)
- [Data dictionary](../data/data-dictionary.md)
- [RBAC permissions](../data/rbac.md)

## Core Entities

- `dealerships` defines the tenant boundary.
- `app_users` stores authenticated staff and integration users.
- `customers` stores lead customer profiles.
- `vehicles` stores vehicles of interest.
- `lead_sources` stores website/source taxonomy.
- `campaigns` stores marketing attribution.
- `leads` stores the core sales lead.
- `lead_assignments` stores assignment history.
- `lead_activities` stores follow-up timeline events and automatic `STATUS_CHANGE` audit rows with previous and new status metadata.
- `lead_follow_ups` stores open/completed follow-up tasks linked to activity evidence.
- `lead_closure_requests` stores salesperson closure requests and manager/admin review decisions.
- `notifications` stores persistent lead notifications with read/unread state and JSONB display payloads.

## Schema Governance

- Flyway owns schema evolution.
- Hibernate uses schema validation discipline through application configuration.
- Dealership-scoped foreign keys and indexes support tenant isolation and reviewer-visible query behavior.
- Active assignment uniqueness is enforced with a partial unique index on `lead_assignments(lead_id) where ended_at is null`.
- Open follow-up due queues are indexed by `lead_follow_ups(status, due_at)` and lead detail ordering is indexed by `lead_id, status, due_at`.
- Pending closure queues are indexed by `lead_closure_requests(status, created_at)` and protected by a partial unique index on one pending request per lead.
- Notification retention deletes only read rows where `expires_at <= now`; unread notification rows keep `expires_at` null.
