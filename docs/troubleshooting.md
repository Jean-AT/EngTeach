# Troubleshooting

## Application will not start in production

Check `NVIDIA_API_KEY`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `ENGTEACH_IDENTITY_SECRET`. Production startup intentionally fails fast when one is blank. Never paste the secret values into an issue or log.

## Flyway migration fails

Confirm the database is reachable and the configured user can create or alter the schema. Check `GET /api/v1/system/readiness` after fixing connectivity. Do not edit an already-applied migration; add a new numbered migration and deploy it through the normal release path.

## Requests return 401

Confirm the `Authorization: Bearer <token>` header is present, the token was issued for the intended learner, and `ENGTEACH_IDENTITY_SECRET` matches the identity issuer. A malformed or tampered token is rejected by design.

## AI health is unavailable

Check `NVIDIA_BASE_URL`, `NVIDIA_MODEL`, outbound network policy, and provider quota. `NVIDIA_API_KEY` is read only by the backend. Typed deterministic feedback remains available when AI evaluation is unavailable; retryable failures are visible in aggregate usage metrics.

## Browser requests fail while curl works

Configure the reverse proxy or application CORS policy for the exact deployed client origin. Use HTTPS for both origins and do not use wildcard origins with bearer credentials.

## Where to look next

Use the `X-Correlation-Id` response header with server logs, `/api/v1/system/readiness`, `/api/v1/system/observability`, and `/api/v1/system/ai-health`. Do not include the request body in diagnostic reports.
