# 08 - Appendices

## AI Collaboration

GenAI was used to evaluate scenario viability, produce a strict implementation plan, draft diagrams and API contracts, and help implement tests. The generated output was constrained by the assessment, the reference backend conventions, and executable verification. The final implementation was validated through tests and build commands rather than accepted directly from generated code.

## AI Collaboration Narrative

I used GenAI as a planning and implementation collaborator, not as an unchecked code generator. The workflow was:

1. Read the assessment and selected Scenario C because it offers the best 7-day balance of business value, technical depth, and implementation risk.
2. Directed the AI to produce a documentation-first plan with explicit user stories, Given/When/Then acceptance criteria, Mermaid diagrams, ERD, RBAC table, API contract, and test names.
3. Used the reference Spring backend to align infrastructure, Docker, Flyway, logging, request IDs, and package boundaries.
4. Verified the generated implementation through backend unit/integration tests, frontend unit/e2e tests, Flyway-backed PostgreSQL schema checks, Redis-backed realtime behavior, notification persistence, and build commands.
5. Refined the implementation to keep controllers thin, business logic in service interfaces, infrastructure behind ports, and Redis/SSE or persistence details outside application use cases.

Quality ownership remained with the engineer: every AI-generated design decision was checked against the challenge requirements, the repository conventions, and executable tests.

## Video Submission Outline

1. Introduce the chosen Scenario C and why it was selected.
2. Walk through the context, architecture, sequence, and ERD diagrams.
3. Show the full-stack app running locally with the Spring API and React dashboard.
4. Demonstrate lead inbox, lead detail, activity logging, follow-up scheduling/completion, manager assignment, salesperson closure request, manager review, notifications, and realtime dashboard refresh.
5. Explain the AI collaboration and verification strategy.

## Verification Commands

```bash
cd backend && ./gradlew test
cd backend && ./gradlew bootJar
cd backend && docker build .
cd frontend && npm test -- --run
cd frontend && npm run build
cd frontend && npm run e2e
git diff --check
```
