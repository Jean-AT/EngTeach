# Voice beta privacy boundary

The client requires explicit, affirmative consent before a voice exercise can start. Consent is stored locally as a UI preference and can be withdrawn at any time. The product explains that audio would be processed by the configured speech/AI provider.

The current MVP has no retained recording or audio table. The consent control is the only client voice entry point, and typed score history is independent and is not deleted by withdrawing audio consent. The upload boundary accepts WebM or WAV magic bytes, limits files to 10 MB and 60 seconds, validates content before any provider call, and deletes its temporary file in a `finally` block. It returns metadata only; it does not retain the recording. Logs and metrics must continue to record metadata only—not audio payloads.
