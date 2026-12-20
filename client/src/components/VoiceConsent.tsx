import { useState } from "react";
import VoiceRecorder, { RecordingProps } from "./VoiceRecorder";

export default function VoiceConsent({ onType, ...props }: RecordingProps & { onType: () => void }) {
  const [consent, setConsent] = useState(false);
  const supported = typeof navigator.mediaDevices?.getUserMedia === "function" && typeof window.MediaRecorder === "function";
  return <section className="stack voice" aria-label="Voice practice">
    {supported ? <>
      <div><h2>Speak your answer</h2>
        <p>Record up to 60 seconds. Your browser may send audio to its speech service for transcription.
          You can edit or enter the transcript before submitting. EngTeach saves only the approved text and duration.</p>
        <small>Replay is available until you leave this exercise. Switching to typing or withdrawing consent discards audio.</small>
      </div>
      <label className="check"><input type="checkbox" checked={consent} disabled={props.busy}
        onChange={e => setConsent(e.target.checked)} />I agree to microphone use and browser transcription for this answer.</label>
      {consent && <VoiceRecorder {...props} />}
    </> : <p className="error" role="status">Recording isn’t available in this browser. Open a supported browser on localhost or HTTPS.</p>}
    <div className="actions">
      <button className="link" onClick={onType} disabled={props.busy}>Switch to typing</button>
      {consent && <button className="link" onClick={() => setConsent(false)} disabled={props.busy}>Withdraw consent</button>}
    </div>
  </section>;
}
