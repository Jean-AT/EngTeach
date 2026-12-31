import { useEffect, useRef, useState } from "react";
import AudioValidation from "./AudioValidation";
import TranscriptReview from "./TranscriptReview";
import { RecordingPreview } from "./VoiceFeedback";

const MAX_MS = 60_000;
const MAX_BYTES = 10 * 1024 * 1024;

type Speech = {
  continuous: boolean;
  lang: string;
  interimResults: boolean;
  start: () => void;
  stop: () => void;
  abort: () => void;
  onresult: (event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void;
  onerror: () => void;
};

declare global {
  interface Window {
    SpeechRecognition?: new () => Speech;
    webkitSpeechRecognition?: new () => Speech;
  }
}

type Capture = {
  recorder?: MediaRecorder;
  stream?: MediaStream;
  speech?: Speech;
  timer?: number;
  timeout?: number;
  started?: number;
  duration?: number;
};

export type RecordingProps = {
  busy: boolean;
  onSubmit: (text: string, audio: Blob, duration: number) => void;
};

function release(capture?: Capture) {
  if (!capture) return;
  clearTimeout(capture.timeout);
  clearInterval(capture.timer);
  if (capture.recorder?.state === "recording") capture.recorder.stop();
  capture.stream?.getTracks().forEach(track => track.stop());
  capture.speech?.abort();
}

export default function VoiceRecorder({ busy, onSubmit }: RecordingProps) {
  const current = useRef<Capture | null>(null);
  const [state, setState] = useState<"idle" | "asking" | "recording" | "stopping" | "review">("idle");
  const [message, setMessage] = useState("");
  const [seconds, setSeconds] = useState(0);
  const [audio, setAudio] = useState<Blob | null>(null);
  const [transcript, setTranscript] = useState("");
  const [manual, setManual] = useState(false);

  function discard() {
    const previous = current.current;
    current.current = null;
    if (previous) release(previous);
  }

  useEffect(() => {
    window.addEventListener("pagehide", discard);
    return () => {
      window.removeEventListener("pagehide", discard);
      discard();
    };
  }, []);

  function reset(reason: string) {
    discard();
    setState("idle");
    setAudio(null);
    setTranscript("");
    setManual(false);
    setSeconds(0);
    setMessage(reason);
  }

  function recognize(capture: Capture) {
    const Recognition = window.SpeechRecognition ?? window.webkitSpeechRecognition;
    if (!Recognition) {
      setManual(true);
      return;
    }
    try {
      const speech = new Recognition();
      speech.lang = "en-US";
      speech.continuous = true;
      speech.interimResults = true;
      speech.onresult = event => {
        if (current.current !== capture) return;
        setTranscript(Array.from(event.results, result => result[0].transcript.trim()).join(" ").trim());
      };
      speech.onerror = () => {
        if (current.current === capture) setManual(true);
      };
      capture.speech = speech;
      speech.start();
    } catch {
      setManual(true);
    }
  }

  function stop(capture: Capture) {
    if (capture !== current.current || capture.recorder?.state !== "recording") return;
    capture.duration = Math.min(MAX_MS, Math.max(1, Date.now() - capture.started!));
    clearTimeout(capture.timeout);
    clearInterval(capture.timer);
    setState("stopping");
    capture.recorder.stop();
    capture.stream?.getTracks().forEach(track => track.stop());
    capture.speech?.stop();
  }

  async function start() {
    reset("");
    const capture: Capture = {};
    current.current = capture;
    setState("asking");
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      if (current.current !== capture) {
        stream.getTracks().forEach(track => track.stop());
        return;
      }
      capture.stream = stream;
      const mimeType = ["audio/webm", "audio/wav"].find(type => MediaRecorder.isTypeSupported?.(type));
      const recorder = new MediaRecorder(stream, mimeType ? { mimeType } : undefined);
      capture.recorder = recorder;
      const chunks: Blob[] = [];
      recorder.ondataavailable = event => { if (event.data.size) chunks.push(event.data); };
      recorder.onerror = () => {
        if (capture === current.current) reset("Recording failed. Check your microphone and try again, or switch to typing.");
      };
      recorder.onstop = () => {
        if (capture !== current.current) return;
        clearInterval(capture.timer);
        clearTimeout(capture.timeout);
        stream.getTracks().forEach(track => track.stop());
        if (!capture.duration) {
          capture.duration = Math.min(MAX_MS, Math.max(1, Date.now() - capture.started!));
          capture.speech?.stop();
        }
        const blob = new Blob(chunks, { type: recorder.mimeType || chunks[0]?.type });
        if (!blob.size || blob.size > MAX_BYTES) {
          reset("Recording was empty or larger than 10 MB. Try a shorter recording or switch to typing.");
          return;
        }
        setAudio(blob);
        setState("review");
        setMessage("Recording ready. Listen back and check your words before submitting.");
      };
      recorder.start();
      capture.started = Date.now();
      setState("recording");
      capture.timer = window.setInterval(() => setSeconds(Math.floor((Date.now() - capture.started!) / 1000)), 250);
      capture.timeout = window.setTimeout(() => stop(capture), MAX_MS);
      recognize(capture);
    } catch (cause) {
      if (current.current !== capture) return;
      reset(cause instanceof DOMException && cause.name === "NotAllowedError"
        ? "Microphone permission was denied. Allow access in browser settings or switch to typing."
        : "The microphone couldn’t start. Check that it’s connected or switch to typing.");
    }
  }

  const duration = current.current?.duration;
  return <div className="stack recorder">
    <div className="actions">
      {state === "idle" && <button onClick={start} disabled={busy}>Start recording</button>}
      {state === "asking" && <span role="status">Waiting for microphone permission…</span>}
      {state === "recording" && <>
        <span className="recording" role="timer">Recording · {seconds} / 60s</span>
        <button onClick={() => stop(current.current!)}>Stop recording</button>
      </>}
      {state === "stopping" && <span role="status">Preparing your recording…</span>}
      {["asking", "recording"].includes(state) && <button className="outline"
        onClick={() => reset("Recording cancelled.")}>Cancel recording</button>}
    </div>
    {message && <p role="status">{message}</p>}
    {state === "recording" && transcript && <blockquote>{transcript}</blockquote>}
    {manual && <small>Live transcription is unavailable. You can enter your own transcript after recording.</small>}
    {state === "review" && audio && duration && <>
      <RecordingPreview audio={audio} />
      <div className="actions">
        <button className="outline" onClick={start} disabled={busy}>Record again</button>
        <button className="link" onClick={() => reset("Recording deleted.")} disabled={busy}>Delete recording</button>
      </div>
      <TranscriptReview transcript={transcript} busy={busy} onApprove={text => onSubmit(text, audio, duration)} />
      {/^audio\/(webm|wav)/.test(audio.type) && <AudioValidation audio={audio} duration={duration} disabled={busy} />}
    </>}
  </div>;
}
