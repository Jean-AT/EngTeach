import { FormEvent, useState } from "react";
import FeedbackPanel from "./FeedbackPanel";
import AttemptComparison from "./AttemptComparison";

type FeedbackState = "idle" | "loading" | "success" | "failure";

type Props = {
  onEvaluate?: (answer: string) => Promise<void>;
};

const DRAFT_KEY = "engteach.typedAnswerDraft";

export default function TypedPracticeDraft({ onEvaluate }: Props) {
  const [answer, setAnswer] = useState(() => window.localStorage.getItem(DRAFT_KEY) ?? "");
  const [feedbackState, setFeedbackState] = useState<FeedbackState>("idle");

  function updateAnswer(value: string) {
    setAnswer(value);
    window.localStorage.setItem(DRAFT_KEY, value);
  }

  async function requestFeedback(event: FormEvent) {
    event.preventDefault();
    if (!onEvaluate || !answer.trim()) return;
    setFeedbackState("loading");
    try {
      await onEvaluate(answer);
      setFeedbackState("success");
    } catch {
      // Keep the draft in localStorage so provider or network failures cannot erase the answer.
      setFeedbackState("failure");
    }
  }

  return (
    <section className="practice-panel" aria-labelledby="typed-practice-heading">
      <p className="eyebrow">TYPED PRACTICE</p>
      <h2 id="typed-practice-heading">Your answer</h2>
      <p id="typed-practice-help">Keyboard-only practice is available even when microphone access is unavailable.</p>
      <p className="privacy-notice" id="ai-processing-notice">
        When you request feedback, your submitted answer and the current question may be processed by our AI provider.
      </p>
      <form onSubmit={requestFeedback}>
        <label htmlFor="typed-answer">Answer</label>
        <textarea
          id="typed-answer"
          aria-describedby="typed-practice-help"
          value={answer}
          onChange={(event) => updateAnswer(event.target.value)}
          placeholder="Write your answer here"
        />
        {onEvaluate && (
          <button disabled={feedbackState === "loading" || !answer.trim()} type="submit">
            {feedbackState === "loading" ? "Getting feedback…" : "Get feedback"}
          </button>
        )}
        <p aria-live="polite" className="status-message">
          {feedbackState === "success" && "Feedback is ready."}
          {feedbackState === "failure" && "Feedback is temporarily unavailable. Your answer is saved; try again later."}
        </p>
      </form>
      <FeedbackPanel feedback={null} />
      <AttemptComparison comparison={null} />
    </section>
  );
}
