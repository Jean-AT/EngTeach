import type { PracticeAttempt } from "../api";
import { dimensions, ModelResult, overall, readFeedback } from "../feedback";
import { examples } from "../examples";
import { label, textMode } from "../practice";
import AttemptComparison from "./AttemptComparison";
import VoiceFeedback from "./VoiceFeedback";

type Props = {
  attempt: PracticeAttempt;
  previous?: PracticeAttempt;
  busy: boolean;
  aiEnabled: boolean;
  audio?: Blob;
  onDelete: () => void;
  onEvaluate: () => void;
  onRetry: () => void;
  onNext: () => void;
  onBrowse: () => void;
};

function Scores({ result }: { result: ModelResult }) {
  return <section className="panel stack">
    <h2>Overall score · {overall(result)} / 5</h2>
    <small>Average of four language and interview skills. Pronunciation · Not evaluated</small>
    <div className="pair">
      {(Object.keys(dimensions) as Array<keyof typeof dimensions>).map(key => <article className="score" key={key}>
        <h3>{dimensions[key]} · {result[key].value} / 5</h3>
        <p>{result[key].rationale}</p>
      </article>)}
    </div>
  </section>;
}

export default function FeedbackPanel({
  attempt, previous, busy, aiEnabled, audio, onDelete, onEvaluate, onRetry, onNext, onBrowse,
}: Props) {
  const feedback = readFeedback(attempt);
  const result = feedback?.result;
  const notes = feedback?.notes;
  const example = result?.improvedAnswer ?? examples[attempt.questionId];
  const isVoice = attempt.practiceMode === "VOICE";
  return <section className="narrow stack">
    <div className="section-title">
      <button className="link" onClick={onBrowse} disabled={busy}><span aria-hidden="true">←</span> All questions</button>
      <p className="eyebrow">{textMode(attempt.practiceMode)} · Attempt {attempt.attemptNumber}</p>
    </div>
    <div><p className="eyebrow">{label(attempt.questionCategory)}</p>
      <h1>Your feedback</h1><p className="lead">{attempt.questionPrompt}</p></div>
    {feedback && notes ? <>
      <article className="panel stack">
        <div className="section-title">
          <h2>{result ? "AI coaching" : "Local practice notes"}</h2>
          <small>{notes.wordCount} words · {notes.sentenceCount} {notes.sentenceCount === 1 ? "sentence" : "sentences"}</small>
        </div>
        {!result && <p className="muted">{feedback.status === "AI_NOT_CONFIGURED" ? "AI scoring is offline." : "The AI coach didn’t return a usable evaluation."}
          {" "}These notes use your wording and the interview checklist. Grammar, clarity, relevance, technical communication and pronunciation are unscored.</p>}
        <div className="pair feedback-columns">
          <div className="strength"><h3>{result ? "Strengths" : "What we noticed"}</h3>
            <ul>{(result?.strengths ?? notes.observations).map((value, i) => <li key={i}>{value}</li>)}</ul>
          </div>
          <div className="improve"><h3>What to try next</h3>
            <ol>{(result?.improvements ?? notes.improvements).map((value, i) => <li key={i}>{value}</li>)}</ol>
          </div>
        </div>
        <div className="example">
          <h3>{result ? "Suggested answer" : example ? "Example answer" : "Suggested outline"}</h3>
          <p>{example ?? notes.outline}</p>
          <small>{!result && example && "This example was written for the question. "}Adapt it to your own experience.</small>
        </div>
        <div>
          <h3>Checklist for this question</h3>
          <ul>{notes.checkpoints.map(item => <li key={item}>{item}</li>)}</ul>
        </div>
        {aiEnabled && !result && <div><button className="outline" disabled={busy} onClick={onEvaluate}>Retry AI feedback</button></div>}
      </article>
      {result && <Scores result={result} />}
      {previous && <AttemptComparison previous={previous} current={attempt} />}
    </> : !busy && <div className="panel stack">
      <h2>Answer saved</h2>
      <p>Your feedback is still missing. You can request it here without sending your answer twice.</p>
      <button disabled={busy} onClick={onEvaluate}>Get saved answer feedback</button>
    </div>}
    <article className="panel stack">
      <h2>{isVoice ? "Your approved transcript" : "Your answer"}</h2>
      <blockquote>{attempt.answerText}</blockquote>
      {isVoice && <VoiceFeedback attempt={attempt} words={notes?.wordCount ?? attempt.answerText.trim().split(/\s+/).length}
        audio={audio} onDelete={onDelete} />}
    </article>
    <div className="actions next">
      <button disabled={busy} onClick={onNext}>Next question <span aria-hidden="true">→</span></button>
      <button className="outline" disabled={busy} onClick={onRetry}>Retry this question</button>
      <button className="link" disabled={busy} onClick={onBrowse}>Browse questions</button>
    </div>
  </section>;
}
