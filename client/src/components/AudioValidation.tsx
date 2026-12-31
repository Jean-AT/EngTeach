import { useEffect, useRef, useState } from "react";
import { apiBase, identityKey } from "../api";

type Props = { audio: Blob; duration: number; disabled: boolean };

export default function AudioValidation({ audio, duration, disabled }: Props) {
  const request = useRef<XMLHttpRequest | null>(null);
  const [progress, setProgress] = useState<number | null>(null);
  const [message, setMessage] = useState("");

  function cancel() {
    const pending = request.current;
    request.current = null;
    pending?.abort();
  }
  useEffect(() => cancel, []);

  function upload() {
    const xhr = new XMLHttpRequest();
    request.current = xhr;
    xhr.open("POST", apiBase + "/audio/validate?durationMillis=" + duration);
    xhr.timeout = 20000;
    const token = localStorage.getItem(identityKey);
    if (token) xhr.setRequestHeader("Authorization", "Bearer " + token);
    xhr.upload.onprogress = event => {
      if (event.lengthComputable && request.current === xhr) setProgress(Math.round(100 * event.loaded / event.total));
    };
    xhr.onloadend = () => {
      if (request.current !== xhr) return;
      request.current = null;
      setProgress(null);
      setMessage(xhr.status === 202
        ? "Audio format verified. The temporary upload was discarded."
        : "The audio check failed. You can retry or submit just the transcript.");
    };
    const body = new FormData();
    body.append("audio", audio, audio.type.startsWith("audio/wav") ? "answer.wav" : "answer.webm");
    setProgress(0);
    setMessage("");
    xhr.send(body);
  }

  return <details>
    <summary>Optional audio format check</summary>
    <p>Uploads this recording to EngTeach to verify the file format. The server deletes its temporary copy after the check. This does not transcribe audio.</p>
    {progress === null ? <button className="outline" disabled={disabled} onClick={upload}>Upload for validation</button>
      : <button className="outline" onClick={() => { cancel(); setProgress(null); setMessage("Upload cancelled."); }}>
        Cancel upload ({progress}%)
      </button>}
    {message && <p role="status">{message}</p>}
  </details>;
}
