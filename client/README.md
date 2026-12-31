# EngTeach client

Run the React + TypeScript client with Node 22 and the Spring API. For a local participant without an existing token, use the [local pilot profile](../README.md#local-interview-practice).

```bash
npm ci
npm run dev -- --host 127.0.0.1 --port 5173 --strictPort
```

Open `http://localhost:5173`. Vite proxies `/api` to `http://127.0.0.1:8080`. Set `ENGTEACH_DEV_API` in the Vite process to use a different API port. A production build uses the same origin by default. Set `VITE_API_BASE_URL` at build time for a separate public API origin and allow the client origin on that API.

The browser keeps its bearer token at `engteach.identityToken`. Use a separate browser profile per participant. Typed drafts are scoped to the session and removed when the server confirms the answer. Switching participants clears access in this browser. Save your externally issued token separately if you plan to return. Voice recordings are kept in memory for the current exercise only.

For a **one-time local upgrade** from an in-memory server, the optional build flag `VITE_PILOT_PROFILE_IMPORT=true` displays **Restore previous profile** for an existing participant with no stored profile. This requires an authenticated, read-only proxy from `GET /api/v1/pilot/previous-profile` to the previous server's `GET /api/v1/learner/profile`. Keep that server available until participants have reviewed and saved their own profiles. Leave the flag off for a fresh setup.

## Practice cards

An AI score of 0, 1 or 2 opens a practice card for that skill, starting with the lowest score. The rubric marks 3/5 as competent. Grammar compares the typed answer or approved transcript with the saved rewrite. Clarity breaks a sample into short steps. Relevance provides a self-check against the interview criteria. Technical communication explains the concept and includes a question with a revealable answer.

Opening cards in feedback or history uses the existing evaluation without contacting the model. Checklist selections last while the feedback is open and leave scores unchanged. Local notes have no scores or cards.

When adding a question, include its ID in `src/questionLessons.ts` and `src/examples.ts`. The browser suite checks coverage against the question catalog.

## Build and test

```bash
npm run build
npx playwright install chromium
```

The browser suite writes synthetic profiles and answers. Use a dedicated disposable PostgreSQL instance and an isolated API on port 18080. Keep the participant pilot separate. For example, from the repository root with Docker and Java 21 available, run these commands in a separate shell.

```bash
export DATABASE_USERNAME=qa
export DATABASE_PASSWORD="$(openssl rand -hex 24)"
export ENGTEACH_IDENTITY_SECRET="$(openssl rand -hex 32)"
export DATABASE_URL=jdbc:postgresql://127.0.0.1:55439/engteach_check
docker run --detach --rm --name engteach-browser-test --tmpfs /var/lib/postgresql/data \
  -p 127.0.0.1:55439:5432 -e POSTGRES_DB=engteach_check -e POSTGRES_USER="$DATABASE_USERNAME" \
  -e POSTGRES_PASSWORD="$DATABASE_PASSWORD" postgres:16-alpine
SPRING_PROFILES_ACTIVE=pilot SERVER_PORT=18080 NVIDIA_API_KEY= ./gradlew bootRun
```

Once the API is ready, run `npm run test:e2e` in `client/` with no other Vite process for this checkout. Playwright starts its own server on port 15174. Tests use a synthetic Chromium audio stream, stub recognition events and real PostgreSQL persistence. They do not measure transcription accuracy on physical microphones.

Stop the test API and run `docker stop engteach-browser-test` to dispose of the isolated database.
