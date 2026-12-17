import { useState } from "react";

type Props = {
  originalTranscript: string;
  onApprove: (transcript: string) => Promise<void>;
};

export default function TranscriptReview({ originalTranscript, onApprove }: Props) {
  const [correction, setCorrection] = useState(originalTranscript);
  const [state, setState] = useState<"idle" | "submitting" | "approved" | "failure">("idle");

  async function approve() {
    if (!correction.trim()) return;
    setState("submitting");
    try {
      await onApprove(correction.trim());
      setState("approved");
    } catch {
      setState("failure");
    }
  }

  return (
    <section className="transcript-review" aria-labelledby="transcript-review-heading">
      <h3 id="transcript-review-heading">Review your transcript</h3>
      <p className="optional">Correct wording before evaluation. Corrections change the text used for language feedback; they do not claim to improve pronunciation.</p>
      <label htmlFor="original-transcript">Original transcript</label>
      <textarea id="original-transcript" readOnly value={originalTranscript} />
      <label htmlFor="corrected-transcript">Your corrected transcript</label>
      <textarea
        id="corrected-transcript"
        value={correction}
        onChange={(event) => {
          setCorrection(event.target.value);
          setState("idle");
        }}
      />
      <button type="button" disabled={!correction.trim() || state === "submitting" || state === "approved"} onClick={approve}>
        {state === "submitting" ? "Submitting approved transcript…" : state === "approved" ? "Transcript sent for evaluation" : "Approve transcript and evaluate"}
      </button>
      <p aria-live="polite" className="status-message">
        {state === "failure" && "Evaluation is temporarily unavailable. Your correction is still here; try again."}
        {state === "approved" && "Evaluation uses your corrected transcript."}
      </p>
    </section>
  );
}
