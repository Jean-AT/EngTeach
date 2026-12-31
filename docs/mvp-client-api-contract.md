# MVP client shell and API contract

This document is the contract between the MVP client and the Spring Boot API. The API is
versioned under `/api/v1`; the client must not depend on unversioned routes.

## Client shell

The MVP client is a React + TypeScript single-page application built with Vite. It is deployed as
a static site on Render and calls the Spring Boot API over HTTPS. The client receives the public
API base URL as build-time configuration (`VITE_API_BASE_URL`); it does not receive provider
credentials, database credentials, or server identity secrets. Provider calls remain server-side.

The shell has four primary areas:

1. Onboarding: learner profile and practice preferences.
2. Practice entry: the next available interview question and session start.
3. Practice workspace: question, typed answer, submit/retry controls, and feedback.
4. History: completed sessions and feedback summaries.

The shell uses the learner identity token from the authentication boundary documented in the
repository README. It sends the token only in the `Authorization: Bearer <token>` header.

## Shared API rules

- Requests and responses use `application/json`.
- Authentication is required for every `/api/v1/learner/**` route.
- IDs are opaque strings to the client.
- Successful mutation responses return the created or updated resource.
- Errors use the existing envelope:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/sessions",
  "violations": [
    { "field": "questionId", "code": "FIELD_INVALID", "message": "must not be blank" }
  ]
}
```

Stable error codes are `UNAUTHORIZED`, `VALIDATION_ERROR`, `RESOURCE_NOT_FOUND`,
`DOMAIN_CONFLICT`, and `INTERNAL_ERROR`. The client displays `message` and field violations but
does not display exception details or retry an unsafe mutation automatically.

## Resource contracts

### Onboarding

`GET /api/v1/learner/profile` returns the current profile. A missing profile returns `404
RESOURCE_NOT_FOUND` and is treated as the onboarding empty state.

`POST /api/v1/learner/profile` creates the profile and returns `201 Created`. `PUT
/api/v1/learner/profile` replaces the current profile and returns `200 OK`.

```json
{
  "careerRole": "BACKEND_ENGINEER",
  "seniority": "MID",
  "technologies": ["Java", "Spring"],
  "englishLevel": "B2",
  "goals": "Explain architecture decisions clearly",
  "preferredPracticeMode": "TYPED"
}
```

Controlled values are `careerRole` (`BACKEND_ENGINEER`, `FRONTEND_ENGINEER`, `FULLSTACK_ENGINEER`,
`DATA_ENGINEER`, `DEVOPS_ENGINEER`, `QA_ENGINEER`, `PRODUCT_MANAGER`, `OTHER`), `seniority`
(`STUDENT`, `JUNIOR`, `MID`, `SENIOR`, `LEAD`), `englishLevel` (`A1`–`C2`), and
`preferredPracticeMode` (`TYPED`, `VOICE`, `BOTH`). `BOTH` lets the learner choose typed or voice
practice per session.

### Questions

`GET /api/v1/questions?practiceMode=TYPED` returns the available question list:

```json
{
  "items": [
    { "id": "q-123", "prompt": "Explain dependency inversion.", "category": "DESIGN" }
  ],
  "nextCursor": null
}
```

An empty catalog is a successful `200` response with `items: []`, not an error.

### Sessions

`POST /api/v1/sessions` starts a session for a question:

```json
{ "questionId": "q-123", "practiceMode": "TYPED" }
```

It returns `201 Created` with `sessionId`, `questionId` and `status` set to `IN_PROGRESS`. `GET
/api/v1/sessions/{sessionId}` returns the session and its current status. Valid statuses are
`IN_PROGRESS`, `SUBMITTED`, `COMPLETED`, and `ABANDONED`.

### Answers

`POST /api/v1/sessions/{sessionId}/answers` submits the typed answer:

```json
{ "text": "The dependency inversion principle moves policy away from implementation details." }
```

The trimmed text must contain 20–5000 characters. A voice answer submits the approved
transcript as `text`, sets `practiceMode` to `VOICE` and may include `durationMillis` from 1 to
60000. The response is a saved attempt with `evaluationStatus` set to `PENDING`. A repeated
submission returns `409 DOMAIN_CONFLICT`. Read the existing attempt before retrying.

### Feedback

The client requests feedback immediately after saving the answer with
`POST /api/v1/sessions/{sessionId}/feedback`. The endpoint returns the same attempt with
`evaluationStatus` set to `COMPLETED`. The `evaluationResultJson` field contains serialized
`notes`, optional model `result`, `status`, evaluated and unavailable dimensions and the version
trace. `AI_NOT_CONFIGURED` and `RETRYABLE_AI_UNAVAILABLE` identify local notes. A successful
model evaluation uses `COMPLETE` and four scores from 0 to 5.

`GET /api/v1/sessions/{sessionId}/feedback` reads the saved attempt. A pending attempt
returns `202` and can be evaluated with the POST above. A completed attempt returns `200`.
Repeated POSTs reuse the result. The explicit `?retryAi=true` flag can upgrade fallback
notes when a provider is available. Successful AI feedback is never replaced.

`GET /api/v1/sessions/history` lists the current learner's attempts across all questions,
newest first. `GET /api/v1/sessions/{sessionId}/history` returns its chronological retry chain.

### Retries

`POST /api/v1/sessions/{sessionId}/retries` opens another session for the same question.
It takes the parent session ID from the path and requires no request body.

It returns `201 Created` with the new `sessionId` and `status: "IN_PROGRESS"`. Retry creation is
explicit and never silently resubmits an answer.

## Client state model

Every screen models `loading`, `ready`, `empty`, `validationError`, and `failure` states. The
client maps HTTP outcomes as follows:

| State | Trigger | UI behavior |
| --- | --- | --- |
| Loading | Request in flight | Show a labelled skeleton or spinner; disable duplicate submit |
| Ready | Successful response with data | Render content and available actions |
| Empty | `200` with no items or `404 RESOURCE_NOT_FOUND` for optional data | Explain what is missing and provide the next action |
| Validation | `400 VALIDATION_ERROR` | Keep user input, show field violations, focus the first invalid field |
| Failure | `401`, `409`, `5xx`, timeout, or network error | Show safe message, preserve draft where possible, offer sign-in/retry |

Only idempotent reads may be retried automatically. POST requests require an explicit user action
after a failure. Microphone permission is not part of onboarding: declining or skipping it leaves
the profile valid and does not block typed practice.

## Secret boundary

The client bundle may contain only the public API URL and user-scoped authentication material. It
must never contain or request NVIDIA credentials, database credentials, `ENGTEACH_IDENTITY_SECRET`,
provider URLs that require private credentials, or server environment files. The backend owns all
provider communication and redacts secrets from logs and API responses.
