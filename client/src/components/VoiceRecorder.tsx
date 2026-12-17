import { useRef, useState } from "react";

const MAX_SECONDS = 60;
const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export default function VoiceRecorder() {
  const [recording, setRecording] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [message, setMessage] = useState("");
  const [audio, setAudio] = useState<Blob | null>(null);
  const recorder = useRef<MediaRecorder | null>(null);
  const stream = useRef<MediaStream | null>(null);
  const startedAt = useRef(0);
  const duration = useRef(0);
  const request = useRef<XMLHttpRequest | null>(null);

  async function start() {
    if (!navigator.mediaDevices?.getUserMedia) {
      setMessage("This browser does not provide microphone recording.");
      return;
    }
    let mediaStream: MediaStream;
    try {
      mediaStream = await navigator.mediaDevices.getUserMedia({ audio: true });
    } catch (cause) {
      setMessage(cause instanceof DOMException && cause.name === "NotAllowedError"
        ? "Microphone permission was denied. Typed practice remains available."
        : "Microphone is unavailable. Typed practice remains available.");
      return;
    }
    const mimeType = MediaRecorder.isTypeSupported("audio/webm") ? "audio/webm" : "";
    const mediaRecorder = new MediaRecorder(mediaStream, mimeType ? { mimeType } : undefined);
    const chunks: BlobPart[] = [];
    mediaRecorder.ondataavailable = (event) => chunks.push(event.data);
    mediaRecorder.onstop = () => {
      const blob = new Blob(chunks, { type: mediaRecorder.mimeType || "audio/webm" });
      setAudio(blob);
      setMessage("Recording ready. Review it before uploading.");
      mediaStream.getTracks().forEach((track) => track.stop());
    };
    mediaRecorder.start();
    recorder.current = mediaRecorder;
    stream.current = mediaStream;
    startedAt.current = Date.now();
    setRecording(true);
    setMessage("Recording… it stops automatically after 60 seconds.");
    window.setTimeout(() => {
      if (recorder.current?.state === "recording") stop();
    }, MAX_SECONDS * 1000);
  }

  function stop() {
    duration.current = Math.min(MAX_SECONDS * 1000, Date.now() - startedAt.current);
    recorder.current?.stop();
    stream.current?.getTracks().forEach((track) => track.stop());
    setRecording(false);
  }

  function upload() {
    if (!audio) return;
    const xhr = new XMLHttpRequest();
    request.current = xhr;
    xhr.open("POST", `${apiBaseUrl}/api/v1/audio/validate?durationMillis=${Math.max(1, duration.current)}`);
    const token = window.localStorage.getItem("engteach.identityToken");
    if (token) xhr.setRequestHeader("Authorization", `Bearer ${token}`);
    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable) setProgress(Math.round((event.loaded / event.total) * 100));
    };
    xhr.onload = () => {
      setUploading(false);
      setMessage(xhr.status >= 200 && xhr.status < 300 ? "Audio accepted for processing; no recording was retained." : "Audio upload failed. You can retry.");
    };
    xhr.onerror = () => { setUploading(false); setMessage("Audio upload failed. You can retry."); };
    const form = new FormData();
    form.append("audio", audio, "voice.webm");
    setUploading(true);
    setProgress(0);
    xhr.send(form);
  }

  function cancel() {
    if (recording) stop();
    request.current?.abort();
    setUploading(false);
    setMessage("Audio action cancelled.");
  }

  return (
    <div className="voice-recorder">
      {!recording && <button type="button" disabled={uploading} onClick={start}>Record audio</button>}
      {recording && <button type="button" onClick={stop}>Stop recording</button>}
      {audio && !recording && <button type="button" disabled={uploading} onClick={upload}>{uploading ? `Uploading ${progress}%…` : "Upload recording"}</button>}
      {(recording || uploading) && <button className="secondary-button" type="button" onClick={cancel}>Cancel</button>}
      <p aria-live="polite" className="status-message">{message}</p>
    </div>
  );
}
