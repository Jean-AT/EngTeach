import { useEffect, useState } from "react";

type Props = {
  audio: Blob;
  transcript: string;
  durationMillis: number;
  onRetry: () => void;
  onDelete: () => void;
};

export default function VoiceFeedback({ audio, transcript, durationMillis, onRetry, onDelete }: Props) {
  const [audioUrl, setAudioUrl] = useState("");

  useEffect(() => {
    const url = URL.createObjectURL(audio);
    setAudioUrl(url);
    return () => URL.revokeObjectURL(url);
  }, [audio]);

  const words = transcript.trim() ? transcript.trim().split(/\s+/).length : 0;
  const wordsPerMinute = durationMillis > 0 ? Math.round((words * 60_000) / durationMillis) : 0;

  function switchToTyping() {
    document.getElementById("typed-answer")?.focus();
  }

  return (
    <section className="voice-feedback" aria-labelledby="voice-feedback-heading">
      <h3 id="voice-feedback-heading">Voice feedback</h3>
      <div className="feedback-columns">
        <div>
          <h4>Transcript evaluation</h4>
          <p>Your approved transcript was sent for text evaluation:</p>
          <blockquote>{transcript}</blockquote>
        </div>
        <div>
          <h4>Speech metrics</h4>
          <ul>
            <li>Speaking rate: {wordsPerMinute} words per minute</li>
            <li>Pronunciation: Not evaluated</li>
          </ul>
        </div>
      </div>
      <label htmlFor="voice-replay">Replay your recording while it is available</label>
      <audio id="voice-replay" controls src={audioUrl}>Audio replay is unavailable in this browser.</audio>
      <div>
        <button type="button" onClick={onRetry}>Record another answer</button>
        <button className="secondary-button" type="button" onClick={switchToTyping}>Switch to typing</button>
        <button className="secondary-button" type="button" onClick={onDelete}>Delete recording</button>
      </div>
    </section>
  );
}
