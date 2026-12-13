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

### Production

Activate the `prod` profile and provide the required variables through the server environment:

```bash
SPRING_PROFILES_ACTIVE=prod \
NVIDIA_API_KEY=... \
DATABASE_URL=... \
DATABASE_USERNAME=... \
DATABASE_PASSWORD=... \
java -jar build/libs/engteach-0.0.1-SNAPSHOT.jar
```

Startup fails immediately with a message listing every missing required environment variable when
production configuration is incomplete. Values are never included in the failure message.

## Status endpoint

`GET /api/v1/system/status` reports which integrations are configured without exposing credentials.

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
