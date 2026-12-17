export type AttemptComparisonData = {
  previousScore: number | null;
  currentScore: number | null;
  correctedProblems: string[];
  nextActions: string[];
};

type Props = {
  comparison: AttemptComparisonData | null;
  onRetry?: () => void;
};

export default function AttemptComparison({ comparison, onRetry }: Props) {
  if (!comparison) {
    return (
      <section className="comparison-panel" aria-labelledby="comparison-heading">
        <h2 id="comparison-heading">Try again to compare attempts</h2>
        <p>Your original answer is preserved. A retry will start a new attempt for the same question.</p>
        {onRetry && <button type="button" onClick={onRetry}>Retry this question</button>}
      </section>
    );
  }

  const scoreChange = comparison.previousScore !== null && comparison.currentScore !== null
    ? comparison.currentScore - comparison.previousScore
    : null;
  return (
    <section className="comparison-panel" aria-labelledby="comparison-heading">
      <h2 id="comparison-heading">Attempt comparison</h2>
      <p className="score-change">
        {scoreChange === null ? "Score comparison is not available yet." : `Score change: ${scoreChange >= 0 ? "+" : ""}${scoreChange}`}
      </p>
      <h3>Corrected problems</h3>
      {comparison.correctedProblems.length === 0 ? <p>No corrected problems recorded yet.</p> : <ul>{comparison.correctedProblems.map((problem) => <li key={problem}>{problem}</li>)}</ul>}
      <h3>Next actions</h3>
      <ol>{comparison.nextActions.map((action) => <li key={action}>{action}</li>)}</ol>
      {onRetry && <button type="button" onClick={onRetry}>Practice again</button>}
    </section>
  );
}
