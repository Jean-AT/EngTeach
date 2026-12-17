import { useRef, useState } from "react";
import TranscriptReview from "./TranscriptReview";
import VoiceFeedback from "./VoiceFeedback";

const MAX_SECONDS = 60;
const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

type SpeechResultEvent = Event & { resultIndex: number; results: { length: number; [index: number]: { [index: number]: { transcript: string }; isFinal: boolean } } };
type SpeechRecognitionLike = {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((event: SpeechResultEvent) => void) | null;
  onerror: (() => void) | null;
  start: () => void;
  stop: () => void;
};
type SpeechRecognitionConstructor = new () => SpeechRecognitionLike;

declare global {
  interface Window {
    SpeechRecognition?: SpeechRecognitionConstructor;
    webkitSpeechRecognition?: SpeechRecognitionConstructor;
  }
}

type Props = { onTranscriptApproved?: (transcript: string) => Promise<void> };

export default function VoiceRecorder({ onTranscriptApproved }: Props) {
  const [recording, setRecording] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [message, setMessage] = useState("");
  const [audio, setAudio] = useState<Blob | null>(null);
  const [transcript, setTranscript] = useState("");
  const [approvedTranscript, setApprovedTranscript] = useState("");
  const [transcriptionAvailable, setTranscriptionAvailable] = useState(true);
  const recorder = useRef<MediaRecorder | null>(null);
  const stream = useRef<MediaStream | null>(null);
  const startedAt = useRef(0);
  const duration = useRef(0);
  const request = useRef<XMLHttpRequest | null>(null);
  const speech = useRef<SpeechRecognitionLike | null>(null);
  const finalTranscript = useRef("");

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
    const SpeechRecognition = window.SpeechRecognition ?? window.webkitSpeechRecognition;
    finalTranscript.current = "";
    setTranscript("");
    setTranscriptionAvailable(Boolean(SpeechRecognition));
    if (SpeechRecognition) {
      const recognition = new SpeechRecognition();
      recognition.continuous = true;
      recognition.interimResults = true;
      recognition.lang = "en-US";
      recognition.onresult = (event) => {
        let interim = "";
        for (let index = event.resultIndex; index < event.results.length; index += 1) {
          const result = event.results[index];
          if (result.isFinal) finalTranscript.current += result[0].transcript;
          else interim += result[0].transcript;
        }
        setTranscript(`${finalTranscript.current} ${interim}`.trim());
      };
      recognition.onerror = () => setTranscriptionAvailable(false);
      speech.current = recognition;
      recognition.start();
    }
    const chunks: BlobPart[] = [];
    mediaRecorder.ondataavailable = (event) => chunks.push(event.data);
    mediaRecorder.onstop = () => {
      const blob = new Blob(chunks, { type: mediaRecorder.mimeType || "audio/webm" });
      setAudio(blob);
      setMessage("Recording ready. Review it before uploading.");
      mediaStream.getTracks().forEach((track) => track.stop());
      speech.current?.stop();
      setTranscript(finalTranscript.current.trim() || transcript.trim());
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
    speech.current?.stop();
    speech.current = null;
    setTranscript("");
    setApprovedTranscript("");
    setUploading(false);
    setMessage("Audio action cancelled.");
  }

  async function approveTranscript(value: string) {
    if (onTranscriptApproved) await onTranscriptApproved(value);
    setApprovedTranscript(value);
  }

  function retry() {
    setAudio(null);
    setTranscript("");
    setApprovedTranscript("");
    setMessage("Ready to record another answer.");
  }

  function deleteRecording() {
    setAudio(null);
    setTranscript("");
    setApprovedTranscript("");
    setMessage("Recording deleted. Your score history was not changed.");
  }

  return (
    <div className="voice-recorder">
      {!recording && <button type="button" disabled={uploading} onClick={start}>Record audio</button>}
      {recording && <button type="button" onClick={stop}>Stop recording</button>}
      {audio && !recording && <button type="button" disabled={uploading} onClick={upload}>{uploading ? `Uploading ${progress}%…` : "Upload recording"}</button>}
      {(recording || uploading) && <button className="secondary-button" type="button" onClick={cancel}>Cancel</button>}
      <p aria-live="polite" className="status-message">{message}</p>
      {audio && !recording && !transcriptionAvailable && <p role="status">Live transcription is unavailable in this browser. Typed practice remains available.</p>}
      {audio && !recording && transcriptionAvailable && transcript && onTranscriptApproved && (
        <TranscriptReview originalTranscript={transcript} onApprove={approveTranscript} />
      )}
      {audio && !recording && approvedTranscript && (
        <VoiceFeedback
          audio={audio}
          transcript={approvedTranscript}
          durationMillis={duration.current}
          onRetry={retry}
          onDelete={deleteRecording}
        />
      )}
    </div>
  );
}
