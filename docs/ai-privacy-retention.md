# Feedback, privacy and retention

EngTeach uses the interview question, expected competencies, role, seniority, English level and submitted text to request feedback. The client discloses this before submission. Credentials, other attempts, learner IDs, raw audio and profile goals are excluded from the prompt.

The server saves each submitted answer or approved transcript in PostgreSQL with its feedback, rubric version, prompt version and available model identifier. A retry creates a separate session. Removing a local recording leaves this history intact. Provider-side retention depends on the configured provider.

Without a configured provider, practice notes use observable text signals and question-specific guidance. The client labels the prepared example separately. When a provider returns valid structured feedback, its scores and explanations supply the language evaluation. Local text signals remain available for comparisons. Invalid or missing model results do not produce scores. The learner can retry a failed AI evaluation without resubmitting an answer.

Within a one-minute request window, the server deduplicates successful model responses by attempt ID and prompt version. The next window replaces the cache. Logs and telemetry must exclude submitted text, prompt contents, API keys, authorization headers and audio payloads. The aggregate counters at `/api/v1/system/ai-usage` reset on restart.
