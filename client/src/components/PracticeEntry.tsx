import { useEffect, useMemo, useState } from "react";
import { loadQuestions, Question, resumeSession, Session, startSession } from "../api";

const SESSION_KEY = "engteach.activeSessionId";

export default function PracticeEntry() {
  const [questions, setQuestions] = useState<Question[]>([]);
  const [selectedDifficulty, setSelectedDifficulty] = useState("ALL");
  const [state, setState] = useState<"loading" | "ready" | "empty" | "failure">("loading");
  const [session, setSession] = useState<Session | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    const activeSessionId = window.localStorage.getItem(SESSION_KEY);
    Promise.all([
      loadQuestions(),
      activeSessionId ? resumeSession(activeSessionId).catch(() => null) : Promise.resolve(null),
    ])
      .then(([loaded, resumed]) => {
        setQuestions(loaded);
        setSession(resumed);
        setState(loaded.length ? "ready" : "empty");
      })
      .catch((cause: Error) => {
        setError(cause.message);
        setState("failure");
      });
  }, []);

  const visibleQuestions = useMemo(
    () => selectedDifficulty === "ALL" ? questions : questions.filter((question) => question.difficulty === selectedDifficulty),
    [questions, selectedDifficulty],
  );
  const recommendation = visibleQuestions[0];

  async function begin(question: Question) {
    setError("");
    try {
      const created = await startSession(question.id, "TYPED");
      window.localStorage.setItem(SESSION_KEY, created.sessionId);
      setSession(created);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to start practice");
    }
  }

  return (
    <section className="entry-panel" id="practice-entry" aria-labelledby="practice-entry-heading">
      <p className="eyebrow">DAILY PRACTICE</p>
      <h2 id="practice-entry-heading">Choose your next question</h2>
      {state === "loading" && <p aria-live="polite" role="status">Loading recommendations…</p>}
      {state === "failure" && <p aria-live="assertive" className="error" role="alert">{error}</p>}
      {state === "empty" && <p role="status">No questions match your profile yet.</p>}
      {state === "ready" && (
        <>
          <label className="filter-label">Difficulty
            <select value={selectedDifficulty} onChange={(event) => setSelectedDifficulty(event.target.value)}>
              <option>ALL</option><option>EASY</option><option>MEDIUM</option><option>HARD</option>
            </select>
          </label>
          {recommendation && (
            <article className="recommendation">
              <p className="eyebrow">RECOMMENDED</p>
              <h3>{recommendation.prompt}</h3>
              <p>{recommendation.category} · {recommendation.difficulty} · {recommendation.technology}</p>
              <button type="button" onClick={() => begin(recommendation)}>{session?.status === "IN_PROGRESS" ? "Resume practice" : "Start practice"}</button>
            </article>
          )}
          <div className="question-list" aria-label="Alternative questions">
            {visibleQuestions.slice(1).map((question) => (
              <article key={question.id} className="question-item">
                <div><strong>{question.prompt}</strong><span>{question.category} · {question.difficulty}</span></div>
                <button type="button" onClick={() => begin(question)}>Start</button>
              </article>
            ))}
          </div>
        </>
      )}
      {error && state !== "failure" && <p aria-live="assertive" className="error" role="alert">{error}</p>}
      {session && <p aria-live="polite" className="status-message">Session {session.sessionId} is {session.status.toLowerCase().replace("_", " ")}.</p>}
    </section>
  );
}
