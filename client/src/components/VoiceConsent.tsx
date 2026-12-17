import { useEffect, useState } from "react";
import VoiceRecorder from "./VoiceRecorder";

const CONSENT_KEY = "engteach.audioConsent";

type Props = { onTranscriptApproved?: (transcript: string) => Promise<void> };

export default function VoiceConsent({ onTranscriptApproved }: Props) {
  const [consented, setConsented] = useState(() => window.localStorage.getItem(CONSENT_KEY) === "accepted");
  const [message, setMessage] = useState("");
  const [capability, setCapability] = useState<"checking" | "available" | "unsupported" | "denied">("checking");

  useEffect(() => {
    if (!navigator.mediaDevices?.getUserMedia || !window.MediaRecorder) {
      setCapability("unsupported");
      return;
    }
    navigator.permissions?.query({ name: "microphone" as PermissionName })
      .then((permission) => setCapability(permission.state === "denied" ? "denied" : "available"))
      .catch(() => setCapability("available"));
  }, []);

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
      {capability === "checking" && <p role="status">Checking microphone support…</p>}
      {capability === "unsupported" && <p role="status">Microphone recording is unavailable here. Typed practice remains available above.</p>}
      {capability === "denied" && <p role="status">Microphone permission is denied. Typed practice remains available above; change browser permission settings if needed.</p>}
      {consented && capability === "available" && <VoiceRecorder onTranscriptApproved={onTranscriptApproved} />}
      <button className="secondary-button" type="button" onClick={() => updateConsent(false)}>Withdraw consent</button>
      <p aria-live="polite" className="status-message">{message}</p>
      <p className="optional">No retained audio recordings are present to delete. This action does not delete required score history.</p>
    </section>
  );
}
