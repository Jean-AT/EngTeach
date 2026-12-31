import { useState } from "react";
import type { PracticeAttempt } from "../api";
import { readFeedback } from "../feedback";
import { todayCount } from "../practice";

type Props = {
  history: PracticeAttempt[];
  learnerId: string;
  onPractice: () => void;
  onOpen: (attempt: PracticeAttempt) => void;
};

export default function ProgressDashboard({ history, learnerId, onPractice, onOpen }: Props) {
  const storageKey = "engteach.dismissed." + learnerId;
  const [dismissed, setDismissed] = useState(() => (localStorage.getItem(storageKey) ?? "").split(","));
  const insights = [
    { id: "fillers", title: "Watch for repeated fillers", detail: "Try a short pause before your next point.",
      attempts: history.filter(attempt => readFeedback(attempt)?.notes.fillerPhrases.length) },
    { id: "short", title: "Give a little more context", detail: "Add a concrete example and explain its outcome.",
      attempts: history.filter(attempt => (readFeedback(attempt)?.notes.wordCount ?? Infinity) < 12) },
  ].filter(item => item.attempts.length >= 2 && !dismissed.includes(item.id));

  function dismiss(id: string) {
    const next = [...dismissed, id];
    setDismissed(next);
    localStorage.setItem(storageKey, next.join(","));
  }

  return <section className="stack" aria-label="Practice progress">
    <div className="stats">
      <div><strong>{history.length}</strong>Total attempts</div>
      <div><strong>{new Set(history.map(a => a.questionId)).size}</strong>Questions</div>
      <div><strong>{todayCount(history)}</strong>Today</div>
      <div><strong>{history.filter(a => a.practiceMode === "VOICE").length}</strong>Voice attempts</div>
    </div>
    {insights.map(item => <article key={item.id} className="panel">
      <h3>{item.title}</h3><p>{item.detail}</p>
      <div className="actions">
        <button className="link" onClick={() => onOpen(item.attempts[0])}>See latest of {item.attempts.length} examples</button>
        <button className="link" onClick={onPractice}>Practice now</button>
        <button className="link" onClick={() => dismiss(item.id)}>Dismiss</button>
      </div>
    </article>)}
  </section>;
}
