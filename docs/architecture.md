# Architecture

EngTeach is a modular monolith: one Spring Boot process contains independently owned identity, profile, question, session, AI, and system modules. Modules communicate through application services and internal records; controllers are the HTTP boundary and JDBC repositories are the persistence boundary.

```text
client (React/Vite)
        |
        v
HTTP controllers -> application services -> repositories / AI provider adapter
        |                         |
        +-> stable API errors     +-> PostgreSQL via Flyway migrations
```

## Decisions

- **Java 21 + Spring Boot:** one deployable unit keeps the MVP operationally small while package boundaries make later extraction possible.
- **PostgreSQL + Flyway:** schema changes are ordered, reviewed, and applied at startup; credentials come from the hosting environment.
- **Signed learner identity:** the MVP uses a replaceable bearer-token boundary rather than storing passwords. `ENGTEACH_IDENTITY_SECRET` never leaves the server.
- **AI provider port:** services depend on `AiProvider` and internal request/result records. NVIDIA is an adapter, so provider changes do not change public API contracts.
- **Immutable attempts:** retries create a new session and attempt; history is read through a learner-scoped parent chain.
- **Typed-first feedback:** typed answers receive deterministic analysis and optional AI feedback. Pronunciation is explicitly not evaluated for typed input.

## Source map

- `com.engteach.identity`, `profile`, `question`, and `session`: learner journey and persistence.
- `com.engteach.ai`: prompts, rubric schema, provider adapter, resilience, evaluation, and usage metrics.
- `com.engteach.system`: status, readiness, correlation IDs, and operational diagnostics.
- `src/main/resources/db/migration`: append-only Flyway schema history.
