# AI privacy, retention, and usage guardrails

EngTeach sends only the current interview question, its expected competencies, the learner context needed to tailor feedback, and the submitted answer when feedback is requested. Credentials and unrelated learner data are never included in the provider prompt.

The client tells learners before submission that an answer may be processed by an AI provider. Provider logs and application telemetry contain request outcome and aggregate counters only; they do not contain answer text, prompt content, API keys, or authorization headers.

Submitted answers are retained as practice attempts for the learner's practice history. A future deletion operation must delete the attempt and its answer from the application database; derived AI feedback and provider-side processing are not retained by the MVP beyond the provider request lifecycle. Usage counters are in-memory operational metrics and reset when the service restarts.

The `/api/v1/system/ai-usage` endpoint exposes only aggregate request and failure counts for operational monitoring. It does not expose learner identifiers, answer content, or credentials.
