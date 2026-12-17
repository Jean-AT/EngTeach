import { useEffect, useState } from "react";
import { loadHistory, PracticeAttempt } from "../api";

export default function ProgressDashboard() {
  const [history, setHistory] = useState<PracticeAttempt[]>([]);
  const [message, setMessage] = useState("Loading progress…");

  useEffect(() => {
    const sessionId = window.localStorage.getItem("engteach.activeSessionId");
    if (!sessionId) {
      setMessage("Complete a typed practice session to start your progress history.");
      return;
    }
    loadHistory(sessionId)
      .then((attempts) => {
        setHistory(attempts);
        setMessage("");
      })
      .catch((cause: Error) => setMessage(cause.message));
  }, []);

  const rubricVersions = [...new Set(history.map((attempt) => attempt.rubricVersion))];
  const comparable = rubricVersions.length === 1 && history.length >= 2;

  return (
    <section className="dashboard-panel" aria-labelledby="progress-heading">
      <p className="eyebrow">PROGRESS</p>
      <h2 id="progress-heading">Practice progress</h2>
      {message && <p aria-live="polite">{message}</p>}
      {!message && (
        <>
          <div className="metrics">
            <div className="metric"><strong>{history.length}</strong><span>recorded attempts</span></div>
            <div className="metric"><strong>{rubricVersions.length}</strong><span>rubric versions</span></div>
          </div>
          <p className="dashboard-note">
            {comparable
              ? "Scores can be compared because all attempts use the same rubric version."
              : "Score trends are hidden until at least two attempts share the same rubric version."}
          </p>
          <p className="dashboard-note">Pronunciation trends are not shown for typed-only attempts.</p>
        </>
      )}
    </section>
  );
}
