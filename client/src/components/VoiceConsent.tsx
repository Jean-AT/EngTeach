import { useState } from "react";

const CONSENT_KEY = "engteach.audioConsent";

export default function VoiceConsent() {
  const [consented, setConsented] = useState(() => window.localStorage.getItem(CONSENT_KEY) === "accepted");
  const [message, setMessage] = useState("");

  function updateConsent(accepted: boolean) {
    setConsented(accepted);
    if (accepted) {
      window.localStorage.setItem(CONSENT_KEY, "accepted");
      setMessage("Consent saved. Recording can only start after this choice.");
    } else {
      window.localStorage.removeItem(CONSENT_KEY);
      setMessage("Audio consent withdrawn. Recording is disabled.");
    }
  }

  return (
    <section className="voice-consent" aria-labelledby="voice-consent-heading">
      <p className="eyebrow">VOICE BETA</p>
      <h2 id="voice-consent-heading">Before using your microphone</h2>
      <p>Audio is processed by the configured speech/AI provider only when you start a voice exercise after giving consent. EngTeach does not retain recordings in the current MVP, and typed scores are kept separately.</p>
      <label className="consent-label">
        <input type="checkbox" checked={consented} onChange={(event) => updateConsent(event.target.checked)} />
        I understand where audio is processed and consent to microphone use for this exercise.
      </label>
      <button type="button" disabled={!consented} onClick={() => setMessage("Voice recording is not enabled in this pilot build.")}>
        Start voice exercise
      </button>
      <button className="secondary-button" type="button" onClick={() => updateConsent(false)}>Withdraw consent</button>
      <p aria-live="polite" className="status-message">{message}</p>
      <p className="optional">No retained audio recordings are present to delete. This action does not delete required score history.</p>
    </section>
  );
}
