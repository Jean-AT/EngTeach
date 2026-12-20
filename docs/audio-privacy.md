# Voice practice and privacy

The learner chooses **Speak**, grants consent for this answer and presses **Start recording**. The client requests microphone access only at that point. Denying access leaves the typed answer available. Withdrawing consent stops capture and discards local audio.

The browser's speech recognition feature can send audio to its own service. Its availability and policies depend on the browser. When recognition is unavailable or empty, the learner can replay the recording and transcribe it manually. The learner can correct the text before approving it. The feedback API receives the approved text, practice mode and duration. A configured AI coach receives text only.

The optional format check uploads WebM or WAV to the authenticated validation endpoint. It checks the file signature, byte limit of 10 MB and declared duration of up to 60 seconds. It deletes the temporary upload after validation. Checking a file does not transcribe it.

The recording remains in browser memory for replay until the learner leaves the exercise, retries or selects **Delete recording**. EngTeach has no persistent audio table. The history stores approved text, duration and feedback. Estimated words per minute use the approved transcript and elapsed recording time. Editing text changes that estimate. Pronunciation and pauses remain unevaluated.
