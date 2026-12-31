# Pilot deployment

## Configuration and startup

Build and start the backend and database with Docker Compose:

```bash
cp .env.example .env
# Replace every credential placeholder in .env; do not commit it.
docker compose up --build -d
docker compose ps
curl --fail http://localhost:8080/api/v1/system/readiness
```

The application image runs as non-root on Java 21. `prod` startup requires `NVIDIA_API_KEY`, database credentials, and `ENGTEACH_IDENTITY_SECRET`; Compose injects them from the hosting environment and never stores them in the image. Flyway runs migrations during startup and the health check waits for the database.

## HTTPS, CORS, and limits

Terminate HTTPS at the hosting platform or a reverse proxy, forward only to the app's private port, and redirect HTTP to HTTPS. Configure the proxy's allowed origin to the exact deployed client origin; do not use `*` with authenticated requests. Keep the Compose CPU and memory limits as the pilot baseline and set platform request/concurrency limits as well.

## Backups and recovery

Use the hosting provider's encrypted automated PostgreSQL backups with at least daily snapshots and a tested restore before pilot launch. A manual snapshot can be created with `pg_dump --format=custom` from a trusted network. Restore into a new database, validate `/api/v1/system/readiness`, and only then promote it; never run destructive restore commands against the live database.

## Typed-practice smoke test

After obtaining a valid test bearer token from the trusted identity issuer:

```bash
BASE_URL=${BASE_URL:-https://pilot.example.com}
TOKEN=${TOKEN:?TOKEN is required}
SESSION=$(curl --fail --silent "$BASE_URL/api/v1/sessions" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"questionId":"q-java-solid","practiceMode":"TYPED"}')
SESSION_ID=$(printf '%s' "$SESSION" | jq -r .sessionId)
curl --fail --silent "$BASE_URL/api/v1/sessions/$SESSION_ID/answers" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"text":"Dependency inversion keeps policy independent from implementation details."}' \
  | jq -e '.evaluationStatus == "PENDING"'
curl --fail --silent -X POST "$BASE_URL/api/v1/sessions/$SESSION_ID/feedback" \
  -H "Authorization: Bearer $TOKEN" \
  | jq -e '.evaluationStatus == "COMPLETED" and (.evaluationResultJson | fromjson | .notes.wordCount > 0)'
curl --fail --silent "$BASE_URL/api/v1/sessions/$SESSION_ID/history" \
  -H "Authorization: Bearer $TOKEN" | jq -e 'length == 1'
```

The smoke test writes one answer. Use an isolated test database outside participant sessions. It checks session creation, typed submission, stored feedback and history without printing the answer or credentials.
