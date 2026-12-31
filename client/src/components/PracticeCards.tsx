import type { PracticeAttempt } from "../api";
import { examples } from "../examples";
import { competentScore, Dimension, dimensions, ModelResult, Notes } from "../feedback";
import { QuestionLesson, questionLessons } from "../questionLessons";

type Context = {
  attempt: PracticeAttempt;
  result: ModelResult;
  notes: Notes;
};
type LessonProps = Context & { lesson?: QuestionLesson };

// Highlight a small edit only when unchanged words on either side give it context.
function suggestedWording(original: string, suggestion: string) {
  const before = original.trim().split(/\s+/);
  const after = suggestion.trim().split(/\s+/);
  let start = 0;
  while (start < after.length && before[start] === after[start]) start++;
  let end = after.length;
  let previous = before.length;
  while (end > start && previous > start && before[previous - 1] === after[end - 1]) {
    end--;
    previous--;
  }
  if (end === start || end - start > 5 || end - start >= after.length) return suggestion;
  return <>{start > 0 && after.slice(0, start).join(" ") + " "}
    <mark>{after.slice(start, end).join(" ")}</mark>
    {end < after.length && " " + after.slice(end).join(" ")}</>;
}

function Grammar({ attempt, result, notes }: Context) {
  const original = attempt.answerText.trim();
  const rewrite = result.improvedAnswer.trim();
  const changed = original.replace(/\s+/g, " ") !== rewrite.replace(/\s+/g, " ");
  const example = examples[attempt.questionId];
  const alternative = example && example !== original ? example : notes.outline;
  return <>
    <h3>Try saying it this way</h3>
    <div className="pair wording">
      <div><strong>{attempt.practiceMode === "VOICE" ? "Your transcript" : "Your wording"}</strong>
        <p>{original}</p>
      </div>
      <div><strong>{changed ? "Suggested answer" : "Example phrasing"}</strong>
        <p>{changed ? suggestedWording(original, rewrite) : alternative}</p>
      </div>
    </div>
    <p>Read the second version aloud. Then say it again using only details from your own experience.</p>
  </>;
}

function Clarity({ attempt, notes }: Context) {
  const example = examples[attempt.questionId];
  return <>
    <h3>One idea per sentence</h3>
    <p>Lead with your main point. Pause before the example and finish with why it matters.</p>
    {example ? <div className="practice-inset">
      <strong>Example in short steps</strong>
      <ol className="sentence-steps">{example.split(/(?<=[.!?])\s+/).map((line, i) => <li key={i}>{line}</li>)}</ol>
    </div> : <blockquote>{notes.outline}</blockquote>}
  </>;
}

function Relevance({ lesson, attempt, notes }: LessonProps) {
  return <>
    <h3>Answer the question directly</h3>
    <p>{lesson?.focus ?? attempt.questionPrompt}</p>
    {notes.checkpoints.length > 0 && <fieldset className="practice-checklist">
      <legend>Check each point you can explain in your next answer</legend>
      {notes.checkpoints.map(point => <label className="check" key={point}>
        <input type="checkbox" />{point}
      </label>)}
    </fieldset>}
  </>;
}

function TechnicalCommunication({ lesson, notes }: LessonProps) {
  if (!lesson) return <>
    <h3>Explain the main idea</h3>
    <p>Define the concept in plain English, give one example and describe when you would use it.</p>
    <blockquote>{notes.checkpoints[0] ?? notes.outline}</blockquote>
  </>;
  return <>
    <h3>{lesson.topic}</h3>
    <p>{lesson.concept}</p>
    <div className="practice-inset">
      <strong>Quick check</strong>
      <p>{lesson.check}</p>
      <details><summary>Check your answer</summary><p>{lesson.explanation}</p></details>
    </div>
  </>;
}

const lessons = {
  grammar: Grammar,
  clarity: Clarity,
  relevance: Relevance,
  technicalCommunication: TechnicalCommunication,
};

export default function PracticeCards({ areas, ...context }: Context & { areas: Dimension[] }) {
  const { attempt, result } = context;
  const lesson = questionLessons[attempt.questionId];
  return <section className="practice-cards stack" aria-labelledby="practice-cards">
    <div>
      <h2 id="practice-cards" tabIndex={-1}>Practice cards <span className="count">{areas.length}</span></h2>
      <p>Focus on skills below {competentScore} / 5{areas.length > 1 && ", starting with your lowest score"}.</p>
    </div>
    {areas.map(area => {
      const Lesson = lessons[area];
      return <article key={area} id={"practice-" + area} className="panel practice-card"
        aria-label={dimensions[area] + " practice"} tabIndex={-1}>
        <div className="section-title">
          <p className="eyebrow">{dimensions[area]}</p>
          <span className="practice-score">{result[area].value} / 5</span>
        </div>
        <Lesson {...context} lesson={lesson} />
      </article>;
    })}
  </section>;
}
