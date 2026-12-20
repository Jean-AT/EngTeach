import { useState } from "react";
import type { Mode, Question, Session } from "../api";
import { draftKey } from "../practice";
import { QuestionDetails } from "./PracticeEntry";
import TypedPracticeDraft from "./TypedPracticeDraft";
import VoiceConsent from "./VoiceConsent";

type Props = {
  session: Session;
  question: Question;
  busy: boolean;
  aiEnabled: boolean;
  onBack: () => void;
  onSubmit: (text: string, mode: Mode, audio?: Blob, duration?: number) => Promise<void>;
};

export default function PracticeAnswer({ session, question, busy, aiEnabled, onBack, onSubmit }: Props) {
  const key = draftKey(session.sessionId);
  const [mode, setMode] = useState<Mode>(session.practiceMode === "VOICE" && !localStorage.getItem(key) ? "VOICE" : "TYPED");

  return <section className="workspace narrow stack">
    <div className="section-title">
      <button className="link" onClick={onBack} disabled={busy}><span aria-hidden="true">←</span> All questions</button>
      <span className="eyebrow">Attempt {session.attemptNumber}</span>
    </div>
    <article className="panel prompt stack">
      <QuestionDetails question={question} />
      <h1>{question.prompt}</h1>
      <details>
        <summary>What should I cover?</summary>
        <p>{question.answerGuidance}</p>
        <ul>{question.expectedCompetencies.map(idea => <li key={idea}>{idea}</li>)}</ul>
      </details>
    </article>
    <div className="panel stack">
      <div className="switch" role="group" aria-label="Answer mode">
        <button aria-pressed={mode === "TYPED"} onClick={() => setMode("TYPED")} disabled={busy}>Type</button>
        <button aria-pressed={mode === "VOICE"} onClick={() => setMode("VOICE")} disabled={busy}>Speak</button>
      </div>
      {mode === "TYPED"
        ? <TypedPracticeDraft storageKey={key} busy={busy} onSubmit={text => onSubmit(text, "TYPED")} />
        : <VoiceConsent busy={busy} onType={() => setMode("TYPED")}
            onSubmit={(text, audio, duration) => onSubmit(text, "VOICE", audio, duration)} />}
      <small className="privacy">{aiEnabled
        ? "When you ask for feedback, your answer, question and profile level are sent to the AI coach."
        : "You’ll receive local practice notes based on your answer and this question. AI scoring is offline."}</small>
    </div>
  </section>;
}
