import { useEffect, useState } from "react";
import { loadHistory, PracticeAttempt, retrySession } from "../api";

export default function PracticeHistory() {
  const [attempts, setAttempts] = useState<PracticeAttempt[]>([]);
  const [selected, setSelected] = useState<PracticeAttempt | null>(null);
  const [message, setMessage] = useState("Loading history…");

  useEffect(() => {
    const sessionId = window.localStorage.getItem("engteach.activeSessionId");
    if (!sessionId) {
      setMessage("Start practice to build your history.");
      return;
    }
    loadHistory(sessionId)
      .then((loaded) => {
        setAttempts(loaded);
        setMessage(loaded.length ? "" : "Start practice to build your history.");
      })
      .catch((cause: Error) => setMessage(cause.message));
  }, []);

  async function retry(attempt: PracticeAttempt) {
    const session = await retrySession(attempt.sessionId);
    window.localStorage.setItem("engteach.activeSessionId", session.sessionId);
    setMessage("A new retry session is ready in Practice Entry.");
  }

  return (
    <section className="history-panel" aria-labelledby="history-heading">
      <p className="eyebrow">HISTORY</p>
      <h2 id="history-heading">Practice history</h2>
      {message && <p aria-live="polite">{message}</p>}
      {!message && (
        <div className="history-list">
          {attempts.map((attempt) => (
            <article className="history-item" key={attempt.attemptId}>
              <div><strong>{attempt.questionPrompt ?? "Practice attempt"}</strong><span>{attempt.questionCategory ?? "TYPED"} · {attempt.practiceMode ?? "TYPED"} · {new Date(attempt.submittedAt).toLocaleDateString()}</span></div>
              <button type="button" onClick={() => setSelected(attempt)}>Open</button>
            </article>
          ))}
        </div>
      )}
      {selected && (
        <article className="attempt-detail">
          <h3>Attempt detail</h3>
          <p><strong>Status:</strong> {selected.evaluationStatus}</p>
          <p><strong>Answer:</strong> {selected.answerText}</p>
          {selected.evaluationResultJson && <pre>{selected.evaluationResultJson}</pre>}
          {selected.evaluationStatus === "FAILED" && <button type="button" onClick={() => retry(selected)}>Retry evaluation</button>}
        </article>
      )}
    </section>
  );
}
