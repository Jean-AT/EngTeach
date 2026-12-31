# EngTeach

EngTeach is a Spring Boot modular monolith. It requires Java 21 and uses the Gradle wrapper for
builds and tests. Maven 3.9+ configuration is retained for compatibility.

## Configuration

NVIDIA and database credentials are read only from server environment variables. They are never
committed to the repository, embedded in the application configuration, or returned by HTTP
endpoints.

| Variable | Required in production | Purpose |
| --- | --- | --- |
| `NVIDIA_API_KEY` | Yes | NVIDIA API credential |
| `NVIDIA_BASE_URL` | No | NVIDIA API base URL |
| `NVIDIA_MODEL` | No | NVIDIA model identifier |
| `DATABASE_URL` | Yes | JDBC database URL |
| `DATABASE_USERNAME` | Yes | Database username |
| `DATABASE_PASSWORD` | Yes | Database password |
| `ENGTEACH_IDENTITY_SECRET` | Yes | Server-side signing key for learner access |

### Local development

Copy the example configuration and replace every placeholder with a local development value:

```bash
cp .env.example .env
```

Load the variables into the shell and start the application. The `dev` profile is active by
default, so development can start without credentials:

```bash
set -a
source .env
set +a
./gradlew bootRun
```

The local `.env` file is ignored by Git. Never commit real credentials.

### Local interview practice

Start PostgreSQL and set the database variables above. Set a unique `ENGTEACH_IDENTITY_SECRET`
and reuse it between launches so returning browsers can access their own profiles. Then run

```bash
SPRING_PROFILES_ACTIVE=pilot ./gradlew bootRun
```

In a second terminal, start the [web client](client/README.md) and visit
[localhost:5173](http://localhost:5173). The local `pilot` profile binds to loopback and offers
**Start as a new participant**. Each participant gets a fresh random identity. The signup
endpoint is disabled in production. Keep the same browser profile to return to your answers.

The pilot can run without an NVIDIA key. Local notes and example answers remain available.
Only a validated provider response supplies language scores. Browser speech recognition is
optional and learners can review or type the transcript before submitting.

### Production

Activate the `prod` profile and provide the required variables through the server environment:

```bash
SPRING_PROFILES_ACTIVE=prod \
NVIDIA_API_KEY=... \
DATABASE_URL=... \
DATABASE_USERNAME=... \
DATABASE_PASSWORD=... \
ENGTEACH_IDENTITY_SECRET=... \
java -jar build/libs/engteach-0.0.1-SNAPSHOT.jar
```

Startup fails immediately with a message listing every missing required environment variable when
production configuration is incomplete. Values are never included in the failure message.

### Local PostgreSQL

Start the development database and let Flyway create the schema automatically:

```bash
docker compose up -d postgres
set -a
source .env
set +a
./gradlew bootRun
```

The Compose service uses the database variables from `.env` and persists data in the
`engteach-postgres-data` volume. No manual schema changes are required.

## Status endpoint

`GET /api/v1/system/status` reports which integrations are configured without exposing credentials.

## MVP client and API contract

The client shell, deployment target, resource contracts, state model, and secret boundary are
documented in [docs/mvp-client-api-contract.md](docs/mvp-client-api-contract.md).

Architecture, API examples, NVIDIA configuration guidance, and troubleshooting are documented in
[docs/architecture.md](docs/architecture.md), [docs/api-usage.md](docs/api-usage.md), and
[docs/troubleshooting.md](docs/troubleshooting.md). The deployable pilot workflow is in
[docs/pilot-deployment.md](docs/pilot-deployment.md).

### Learner identity

The MVP uses stateless signed bearer tokens so a learner identity can survive across sessions
without storing credentials in the application. A trusted identity issuer creates a token for a
validated learner ID using the server-only `ENGTEACH_IDENTITY_SECRET`; clients send it as
`Authorization: Bearer <learner-id>.<signature>`. Protected learner endpoints resolve the signed
identity, while invalid or missing tokens receive the stable `UNAUTHORIZED` error response.

This keeps authentication small and replaceable. An external identity provider can become the token
issuer later without changing protected endpoint contracts. The identity secret is required in
production and must never be exposed to clients.

All public endpoints use the `/api/v1` version prefix. Errors use a stable JSON envelope with a
machine-readable `code`; validation errors additionally include field-level `violations`. Missing
resources use `RESOURCE_NOT_FOUND`, domain conflicts use `DOMAIN_CONFLICT`, and unexpected failures
return `INTERNAL_ERROR` without exposing exception details.

```json
{
  "application": "engteach",
  "nvidiaConfigured": true,
  "databaseConfigured": true,
  "nvidiaModel": "meta/llama-3.1-8b-instruct"
}
```

## Build and test

Gradle is the authoritative test/build path. Maven configuration is retained for compatibility.

```bash
# Unit tests (excludes tests tagged `integration`)
./gradlew test

# Integration tests (Spring integration + Testcontainers PostgreSQL)
# The PostgreSQL Testcontainers test is skipped with a clear message when Docker is unavailable.
./gradlew integrationTest

# Static checks only
./gradlew checkstyleMain checkstyleTest

# Static checks + unit + integration tests
./gradlew check

# Full build (checks + tests + executable jar)
./gradlew build
```

Useful diagnostics are written to:

- `build/test-results/` (JUnit XML)
- `build/reports/tests/` (HTML test reports)
- `build/reports/checkstyle/` (static analysis)

## CI

GitHub Actions runs static checks, unit/integration tests, and packaging on push/PR, and uploads
test/check reports as workflow artifacts. On failure it also uploads diagnostics artifacts to speed
up triage.
