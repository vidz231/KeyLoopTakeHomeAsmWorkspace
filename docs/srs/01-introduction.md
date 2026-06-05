# 01 - Introduction

## Purpose

This document defines the requirements for **Scenario C: The Sales Lead Management Tool** from the Keyloop technical assessment. The implemented system is a full-stack workspace with a Spring Boot API, React + Vite dashboard, PostgreSQL persistence, Redis realtime delivery, Flyway migrations, RBAC, request tracing, persistent notifications, and optional Datadog telemetry for the core lead-management flows.

## Intended Audience

- Keyloop reviewers evaluating system design, implementation scope, and engineering process.
- Backend engineers extending the lead-management API.
- Frontend engineers extending the React + Vite lead dashboard.
- Operators or reviewers running the full-stack app locally with Docker Compose, Vite, cURL, or OpenAPI.

## Product Scope

The system supports:

- Lead inbox for salespeople and managers.
- Lead detail view with customer, vehicle, campaign/source attribution, assignment, and chronological activity history.
- Follow-up activity logging, follow-up task scheduling, and follow-up task completion.
- Manager-only lead assignment/reassignment.
- Manager/admin manual status updates with status-change timeline evidence.
- Salesperson closure requests with manager/admin approval or rejection.
- Persistent notifications and realtime dashboard refresh for lead changes.
- Email/password login and admin-only creation of sales/manager staff accounts.
- React dashboard for authenticated lead inbox, lead detail, follow-up, status, assignment, closure, notification, and summary workflows.
- Full CRM-oriented data model with dealerships, users, customers, vehicles, campaigns, sources, leads, assignments, activities, follow-up tasks, closure requests, and notifications.

The Spring Boot API and React dashboard are both implemented in this workspace. cURL and OpenAPI remain useful for API-level verification.

## References

- [REST API contract](../api/rest-contract.md)
- [Use cases](04-use-cases.md)
- [High-level architecture](../architecture/high-level-architecture.md)
- [Data dictionary](../data/data-dictionary.md)
- [RBAC permissions](../data/rbac.md)
