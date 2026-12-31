import { useState } from "react";
import { AnswerLength } from "./TypedPracticeDraft";

type Props = { transcript: string; busy: boolean; onApprove: (text: string) => void };

export default function TranscriptReview({ transcript, busy, onApprove }: Props) {
  // Late final recognition results can fill an untouched field, never replace a learner's edits.
  const [edited, setEdited] = useState<string | null>(null);
  const value = edited ?? transcript;
  const length = value.trim().length;

  return <form className="stack" onSubmit={event => {
    event.preventDefault();
    if (length >= 20 && length <= 5000 && !busy) onApprove(value.trim());
  }}>
    <h3>Review your transcript</h3>
    {transcript ? <details><summary>Original transcript</summary><blockquote>{transcript}</blockquote></details>
      : <p role="status">No speech text was received. Play the recording and type what you said below.</p>}
    <label>Approved transcript<textarea rows={5} required value={value} disabled={busy} aria-describedby="length"
      placeholder="Type or correct what you said in English…" maxLength={5000}
      onChange={event => setEdited(event.target.value)} /></label>
    <AnswerLength value={value} />
    <div className="actions"><button type="submit" disabled={busy || length < 20 || length > 5000}>Approve transcript and get feedback</button></div>
  </form>;
}
