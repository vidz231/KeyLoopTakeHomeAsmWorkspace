# 01 - Introduction

## Purpose

This document defines the requirements for **Scenario C: The Sales Lead Management Tool** from the Keyloop technical assessment. The implemented system is a backend-first Spring Boot service with PostgreSQL persistence, Flyway migrations, RBAC, request tracing, and tests for the core lead-management flows.

## Intended Audience

- Keyloop reviewers evaluating system design, implementation scope, and engineering process.
- Backend engineers extending the lead-management API.
- Frontend engineers building the documented ReactJS lead UI/demo client.
- Operators or reviewers running the API locally with Docker Compose and cURL.

## Product Scope

The system supports:

- Lead inbox for salespeople and managers.
- Lead detail view with customer, vehicle, campaign/source attribution, assignment, and chronological activity history.
- Follow-up activity logging.
- Manager-only lead assignment/reassignment.
- Full CRM-oriented data model with dealerships, users, customers, vehicles, campaigns, sources, leads, assignments, and activities.

The ReactJS client is documented as the intended UI/demo surface. The fully implemented service layer is the Spring Boot API.

## References

- [REST API contract](../api/rest-contract.md)
- [Use cases](04-use-cases.md)
- [High-level architecture](../architecture/high-level-architecture.md)
- [Data dictionary](../data/data-dictionary.md)
- [RBAC permissions](../data/rbac.md)
