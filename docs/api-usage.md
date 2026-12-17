# API usage examples

All application endpoints use the `/api/v1` prefix. Protected endpoints require a bearer token issued by the trusted identity boundary.

## Profile and practice

```bash
BASE_URL=${BASE_URL:-http://localhost:8080}
TOKEN=${TOKEN:?TOKEN is required}

curl --fail "$BASE_URL/api/v1/profile" -H "Authorization: Bearer $TOKEN"

curl --fail "$BASE_URL/api/v1/sessions" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"questionId":"q-java-solid","practiceMode":"TYPED"}'

curl --fail "$BASE_URL/api/v1/sessions/{sessionId}/answers" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"text":"Dependency inversion keeps policy independent from implementation details."}'

curl --fail "$BASE_URL/api/v1/sessions/{sessionId}/history" \
  -H "Authorization: Bearer $TOKEN"
```

Answers must contain 20–5000 characters. A duplicate answer submission returns `409 DOMAIN_CONFLICT`; validation failures return `400 VALIDATION_ERROR`. The response includes a correlation ID header for support diagnostics.

## Diagnostics

```bash
curl --fail "$BASE_URL/api/v1/system/status"
curl --fail "$BASE_URL/api/v1/system/readiness"
curl --fail "$BASE_URL/api/v1/system/ai-health"
curl --fail "$BASE_URL/api/v1/system/observability"
```

Diagnostic responses contain configuration state and aggregate metrics only; they never return credentials or answer text.
