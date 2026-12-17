export type FeedbackMetric = {
  label: string;
  score: number | null;
};

export type StructuredFeedback = {
  overall: FeedbackMetric;
  grammar: FeedbackMetric;
  clarity: FeedbackMetric;
  relevance: FeedbackMetric;
  technicalCommunication: FeedbackMetric;
  pronunciation: FeedbackMetric;
  strengths: string[];
  improvements: string[];
  suggestedAnswer: string | null;
};

type Props = {
  feedback: StructuredFeedback | null;
};

function Metric({ metric }: { metric: FeedbackMetric }) {
  return (
    <div className="metric">
      <span>{metric.label}</span>
      <strong aria-label={`${metric.label}: ${metric.score === null ? "Not evaluated" : `${metric.score} out of 100`}`}>
        {metric.score === null ? "Not evaluated" : `${metric.score}/100`}
      </strong>
    </div>
  );
}

export default function FeedbackPanel({ feedback }: Props) {
  if (!feedback) {
    return (
      <section className="feedback-panel" aria-labelledby="feedback-heading">
        <h2 id="feedback-heading">Feedback</h2>
        <p aria-live="polite">Feedback will appear here after your answer is evaluated.</p>
      </section>
    );
  }

  return (
    <section className="feedback-panel" aria-labelledby="feedback-heading">
      <h2 id="feedback-heading">Feedback</h2>
      <div className="metrics" aria-label="Feedback scores">
        <Metric metric={feedback.overall} />
        <Metric metric={feedback.grammar} />
        <Metric metric={feedback.clarity} />
        <Metric metric={feedback.relevance} />
        <Metric metric={feedback.technicalCommunication} />
        <Metric metric={feedback.pronunciation} />
      </div>
      <div className="feedback-columns">
        <div>
          <h3>Strengths</h3>
          <ul>{feedback.strengths.map((strength) => <li key={strength}>{strength}</li>)}</ul>
        </div>
        <div>
          <h3>Prioritized improvements</h3>
          <ol>{feedback.improvements.map((improvement) => <li key={improvement}>{improvement}</li>)}</ol>
        </div>
      </div>
      {feedback.suggestedAnswer && (
        <div className="suggestion">
          <h3>Suggested improved answer</h3>
          <p>{feedback.suggestedAnswer}</p>
          <small>This is a suggestion for practice, not a replacement for your answer.</small>
        </div>
      )}
    </section>
  );
}
