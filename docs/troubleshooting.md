# Troubleshooting

## Application will not start in production

Check `NVIDIA_API_KEY`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `ENGTEACH_IDENTITY_SECRET`. Production startup intentionally fails fast when one is blank. Never paste the secret values into an issue or log.

## Flyway migration fails

Confirm the database is reachable and the configured user can create or alter the schema. Check `GET /api/v1/system/readiness` after fixing connectivity. Do not edit an already-applied migration; add a new numbered migration and deploy it through the normal release path.

## Requests return 401

Confirm the `Authorization: Bearer <token>` header is present, the token was issued for the intended learner, and `ENGTEACH_IDENTITY_SECRET` matches the identity issuer. A malformed or tampered token is rejected by design.

## AI health is unavailable

Check `NVIDIA_BASE_URL`, `NVIDIA_MODEL`, outbound network policy, and provider quota. Only the backend reads `NVIDIA_API_KEY`. The `nvidiaConfigured` flag checks for a configured key. It cannot confirm that NVIDIA accepts the key or returns a valid evaluation.

## Feedback looks the same after changing models

**Local practice notes** come from the answer and the interview checklist. **AI coaching** shows the model that evaluated the answer and four scores out of five. Older attempts keep the feedback saved at submission.

To request an evaluation for a saved answer, open **History → View feedback → Retry AI feedback**. This sends the saved answer, question and learner context to the configured provider and uses quota. It updates the same attempt. Reloading the page does not send another request.

The `pilot` profile makes one request per evaluation and waits up to 45 seconds by default. Use `NVIDIA_READ_TIMEOUT_MILLIS` to adjust the wait within the browser’s 75-second limit. For `nvidia/nemotron-3.5-lightning-30b-a3b`, the server disables extended thinking. Set `NVIDIA_MAX_TOKENS=4096` to give the model room for the full evaluation. Restart the backend after changing environment settings.

## Browser requests fail while curl works

Configure the reverse proxy or application CORS policy for the exact deployed client origin. Use HTTPS for both origins and do not use wildcard origins with bearer credentials.

## Where to look next

Use the `X-Correlation-Id` response header with server logs, `/api/v1/system/readiness`, `/api/v1/system/observability`, and `/api/v1/system/ai-health`. Do not include the request body in diagnostic reports.
