# Speech metrics

EngTeach calculates only signals supported by the captured session metadata and transcript:

- Speaking rate is `word count / duration in seconds * 60`. Words are ASCII alphabetic tokens with an optional apostrophe.
- Pause patterns are the count, sum, and longest duration of measured pause intervals. Intervals are supplied by the recorder/provider and are never guessed from punctuation.
- Filler words count exact, case-insensitive occurrences of `um`, `uh`, `like`, `basically`, and `you know`.
- Pronunciation is provider-supplied only. If no provider signal exists, the result is `Not evaluated`; transcript text is never used to infer accent quality or pronunciation.

The deterministic calculator has representative fixtures for rate, pauses, fillers, invalid timing, and the unsupported pronunciation state.
