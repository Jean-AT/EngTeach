import type { PracticeAttempt } from "../api";
import { overall, readFeedback } from "../feedback";
import { textMode } from "../practice";
import { pace } from "./VoiceFeedback";

export default function AttemptComparison({ previous, current }: { previous: PracticeAttempt; current: PracticeAttempt }) {
  const before = readFeedback(previous);
  const after = readFeedback(current);
  if (!before || !after) return null;
  const removed = before.notes.fillerPhrases.filter(phrase => !after.notes.fillerPhrases.includes(phrase));
  const comparable = before.result && after.result && previous.rubricVersion === current.rubricVersion
    && before.trace.promptVersion === after.trace.promptVersion && before.trace.modelVersion === after.trace.modelVersion;
  const firstRate = pace(previous, before.notes.wordCount);
  const secondRate = pace(current, after.notes.wordCount);

  return <section className="panel stack">
    <h2>Compared with your previous attempt</h2>
    <p>{textMode(previous.practiceMode)} → {textMode(current.practiceMode)} · {before.notes.wordCount} → {after.notes.wordCount} words</p>
    {comparable && <p>Overall score · {overall(before.result!)} → {overall(after.result!)} out of 5</p>}
    {removed.length > 0 && <p>You left out these possible fillers this time — {removed.join(", ")}.</p>}
    {!before.notes.hasStructure && after.notes.hasStructure && <p>This time, you added a transition to organize your answer.</p>}
    {firstRate !== null && secondRate !== null && <p>Estimated pace · {firstRate} → {secondRate} words per minute</p>}
    {previous.practiceMode !== current.practiceMode && <small>Only the answer text is compared across modes.</small>}
    <details><summary>Read your previous answer</summary><blockquote>{previous.answerText}</blockquote></details>
  </section>;
}
