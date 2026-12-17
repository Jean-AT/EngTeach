# Voice beta privacy boundary

The client requires explicit, affirmative consent before a voice exercise can start. Consent is stored locally as a UI preference and can be withdrawn at any time. The product explains that audio would be processed by the configured speech/AI provider.

The current MVP has no audio recorder, upload endpoint, audio table, or retained recording. The voice control therefore remains disabled after consent and does not claim to record. Typed score history is independent and is not deleted by withdrawing audio consent. When recording is implemented, retention must be configurable, deletion must remove only the audio object, and logs/metrics must record metadata only—not audio payloads.
