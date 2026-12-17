import { useEffect, useState } from "react";
import { loadHistory, PracticeAttempt } from "../api";

type Insight = { id: string; title: string; detail: string; attempts: string[] };

function buildInsights(attempts: PracticeAttempt[]): Insight[] {
  const insights: Insight[] = [];
  const fillerAttempts = attempts.filter((attempt) =>
    /\b(um|uh|basically|like|you know)\b/i.test(attempt.answerText),
  );
  if (fillerAttempts.length >= 2) {
    insights.push({
      id: "filler-phrases",
      title: "Communication: filler phrases recur",
      detail: "Try pausing briefly instead of using filler phrases while explaining your reasoning.",
      attempts: fillerAttempts.map((attempt) => attempt.attemptId),
    });
  }
  const shortAttempts = attempts.filter((attempt) => attempt.answerText.trim().split(/\s+/).length < 12);
  if (shortAttempts.length >= 2) {
    insights.push({
      id: "answer-structure",
      title: "Clarity: answers may need more structure",
      detail: "Practice a context → action → result structure and include one concrete example.",
      attempts: shortAttempts.map((attempt) => attempt.attemptId),
    });
  }
  return insights;
}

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
  const [dismissed, setDismissed] = useState<string[]>(() =>
    JSON.parse(window.localStorage.getItem("engteach.dismissedInsights") ?? "[]") as string[],
  );
  const insights = buildInsights(history).filter((insight) => !dismissed.includes(insight.id));

  function dismiss(id: string) {
    const next = [...dismissed, id];
    setDismissed(next);
    window.localStorage.setItem("engteach.dismissedInsights", JSON.stringify(next));
  }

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
          {insights.length > 0 && (
            <div className="insight-list" aria-label="Practice insights">
              <h3>Practice insights</h3>
              {insights.map((insight) => (
                <article className="insight" key={insight.id}>
                  <strong>{insight.title}</strong>
                  <p>{insight.detail}</p>
                  <small>Based on attempts: {insight.attempts.join(", ")}</small>
                  <div><a href="#practice-entry">Practice a related question</a><button type="button" onClick={() => dismiss(insight.id)}>Dismiss</button></div>
                </article>
              ))}
            </div>
          )}
        </>
      )}
    </section>
  );
}
