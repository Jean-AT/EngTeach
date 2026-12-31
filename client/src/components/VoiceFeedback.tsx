import { useEffect, useState } from "react";
import type { PracticeAttempt } from "../api";

export function RecordingPreview({ audio }: { audio: Blob }) {
  const [url, setUrl] = useState("");
  useEffect(() => {
    const preview = URL.createObjectURL(audio);
    setUrl(preview);
    return () => URL.revokeObjectURL(preview);
  }, [audio]);
  return url ? <audio aria-label="Replay recording" controls src={url} /> : null;
}

export function pace(attempt: PracticeAttempt, words: number) {
  return attempt.durationMillis && attempt.durationMillis >= 3000
    ? Math.round(words * 60000 / attempt.durationMillis) : null;
}

type Props = { attempt: PracticeAttempt; words: number; audio?: Blob; onDelete: () => void };

export default function VoiceFeedback({ attempt, words, audio, onDelete }: Props) {
  const rate = pace(attempt, words);
  return <div className="stack">
    <h3>Voice practice</h3>
    {attempt.durationMillis && <p>{(attempt.durationMillis / 1000).toFixed(1)} seconds recorded
      {rate !== null && <> · About {rate} words per minute based on your approved transcript</>}</p>}
    <small>Pronunciation and pauses were not evaluated. Editing the transcript can change the estimated pace.</small>
    {audio ? <>
      <RecordingPreview audio={audio} />
      <div><button className="link" onClick={onDelete}>Delete recording</button></div>
    </> : <small>Only the approved transcript and timing are saved in History.</small>}
  </div>;
}
