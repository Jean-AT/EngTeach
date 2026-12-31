# Pilot observability

The readiness probe is `GET /api/v1/system/readiness`; it reports application availability and executes `SELECT 1` for database readiness. `GET /api/v1/system/observability` exposes aggregate request and evaluation counts plus average latency. `X-Correlation-Id` is accepted or generated on every request and returned in the response; it is safe to include in logs because it contains no answer or credential data.

For a pilot dashboard, graph request count, average request latency, evaluation count, average evaluation latency, provider failures, fallback evaluations, and readiness state. Alert when readiness is `NOT_READY`, provider failures exceed 5% over 5 minutes, or average evaluation latency exceeds 10 seconds. The existing `/api/v1/system/ai-health` endpoint should be checked every minute.
