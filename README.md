# EngTeach

EngTeach is a Spring Boot modular monolith. It requires Java 21 and Maven 3.9 or newer.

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
mvn spring-boot:run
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
java -jar target/engteach-0.0.1-SNAPSHOT.jar
```

Startup fails immediately with a message listing every missing required environment variable when
production configuration is incomplete. Values are never included in the failure message.

## Status endpoint

`GET /api/system/status` reports which integrations are configured without exposing credentials:

```json
{
  "application": "engteach",
  "nvidiaConfigured": true,
  "databaseConfigured": true,
  "nvidiaModel": "meta/llama-3.1-8b-instruct"
}
```

## Validation

```bash
mvn test
mvn package
```
