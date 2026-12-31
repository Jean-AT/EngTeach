import { useState } from "react";

type Props = { storageKey: string; busy: boolean; onSubmit: (text: string) => void };

export function AnswerLength({ value }: { value: string }) {
  const length = value.trim().length;
  return <small id="length" className={length > 0 && length < 20 ? "hint" : ""}>
    {length < 20 ? (20 - length) + " more characters needed" : length + " / 5,000 characters"}
  </small>;
}

export default function TypedPracticeDraft({ storageKey, busy, onSubmit }: Props) {
  const [answer, setAnswer] = useState(() => localStorage.getItem(storageKey) ?? "");
  const [saved, setSaved] = useState(Boolean(answer));
  function update(value: string) {
    setAnswer(value);
    try {
      if (value.trim()) localStorage.setItem(storageKey, value);
      else localStorage.removeItem(storageKey);
      setSaved(Boolean(value.trim()));
    } catch {
      setSaved(false);
    }
  }

  return <form className="stack" onSubmit={event => {
    event.preventDefault();
    if (!busy && answer.trim().length >= 20) onSubmit(answer.trim());
  }}>
    <label>Your answer<textarea id="typed-answer" rows={6} aria-describedby="length" required maxLength={5000}
      value={answer} disabled={busy} placeholder="Write your answer in English. Start with your main idea…"
      onChange={event => update(event.target.value)} /></label>
    <div className="section-title">
      <AnswerLength value={answer} />
      <small role="status">{saved ? "Draft saved on this device" : answer.trim() ? "Keep this page open to preserve your draft" : ""}</small>
    </div>
    <div className="actions">
      <button type="submit" disabled={busy || answer.trim().length < 20}>Get feedback <span aria-hidden="true">→</span></button>
      {answer && <button className="link" type="button" disabled={busy} onClick={() => {
        if (window.confirm("Clear the draft for this question?")) update("");
      }}>Clear draft</button>}
    </div>
  </form>;
}
