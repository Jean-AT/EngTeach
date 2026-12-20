import type { PracticeAttempt } from "../api";
import { readFeedback } from "../feedback";
import { label, textMode } from "../practice";
import ProgressDashboard from "./ProgressDashboard";

type Props = {
  learnerId: string;
  history: PracticeAttempt[];
  onPractice: () => void;
  onOpen: (attempt: PracticeAttempt) => void;
};

export default function PracticeHistory(props: Props) {
  const { history, onPractice, onOpen } = props;
  return <section className="stack">
    <h1>Practice history</h1>
    {history.length ? <>
      <ProgressDashboard {...props} />
      <div className="list panel">{history.map(attempt => {
        const feedback = readFeedback(attempt);
        return <article className="row" key={attempt.attemptId}>
          <div><small>{new Date(attempt.submittedAt).toLocaleString("en", { dateStyle: "medium", timeStyle: "short" })}
            {" · "}{textMode(attempt.practiceMode)} · {label(attempt.questionCategory)} · Attempt {attempt.attemptNumber}</small>
            <h3>{attempt.questionPrompt}</h3>
            <small>{feedback ? feedback.result ? "AI coaching" : "Local practice notes" : "Feedback pending"}</small>
          </div>
          <button className="outline" onClick={() => onOpen(attempt)}>{feedback ? "View feedback" : "Open answer"}</button>
        </article>;
      })}</div>
    </> : <div className="panel empty"><h2>No answers yet</h2>
      <p>After your first answer, you can return here to review feedback and compare retries.</p>
      <button onClick={onPractice}>Choose a question</button></div>}
  </section>;
}
