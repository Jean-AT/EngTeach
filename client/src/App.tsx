import { FormEvent, useEffect, useState } from "react";
import { loadProfile, Profile, saveProfile, submitAnswer } from "./api";
import TypedPracticeDraft from "./components/TypedPracticeDraft";
import PracticeEntry from "./components/PracticeEntry";
import ProgressDashboard from "./components/ProgressDashboard";
import PracticeHistory from "./components/PracticeHistory";
import VoiceConsent from "./components/VoiceConsent";

const initialProfile: Profile = {
  careerRole: "BACKEND_ENGINEER",
  seniority: "JUNIOR",
  technologies: [],
  englishLevel: "B1",
  goals: "",
  preferredPracticeMode: "TYPED",
};

const roles = ["BACKEND_ENGINEER", "FRONTEND_ENGINEER", "FULLSTACK_ENGINEER", "DATA_ENGINEER", "DEVOPS_ENGINEER", "QA_ENGINEER", "PRODUCT_MANAGER", "OTHER"];
const seniorities = ["STUDENT", "JUNIOR", "MID", "SENIOR", "LEAD"];
const englishLevels = ["A1", "A2", "B1", "B2", "C1", "C2"];

export default function App() {
  const [profile, setProfile] = useState<Profile>(initialProfile);
  const [existing, setExisting] = useState(false);
  const [state, setState] = useState<"loading" | "ready" | "saving" | "saved" | "failure">("loading");
  const [error, setError] = useState("");

  useEffect(() => {
    loadProfile()
      .then((saved) => {
        if (saved) {
          setProfile({ ...saved, technologies: saved.technologies ?? [] });
          setExisting(true);
        }
        setState("ready");
      })
      .catch((cause: Error) => {
        setError(cause.message);
        setState("failure");
      });
  }, []);

  function update(field: keyof Profile, value: string | string[]) {
    setProfile((current) => ({ ...current, [field]: value }));
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    setState("saving");
    setError("");
    try {
      const saved = await saveProfile(profile, existing);
      setProfile(saved);
      setExisting(true);
      setState("saved");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to save profile");
      setState("failure");
    }
  }

  async function evaluateAnswer(answer: string) {
    const sessionId = window.localStorage.getItem("engteach.activeSessionId");
    if (!sessionId) throw new Error("Start a practice session before submitting an answer");
    await submitAnswer(sessionId, answer);
  }

  if (state === "loading") return <main className="shell"><p aria-live="polite" role="status">Loading your profile…</p></main>;
  if (state === "failure" && !profile.goals) {
    return <main className="shell"><div className="error" role="alert">{error}</div><button onClick={() => window.location.reload()}>Try again</button></main>;
  }

  return (
    <main className="shell">
      <header>
        <p className="eyebrow">ENGTEACH · ONBOARDING</p>
        <h1>Make practice fit your career.</h1>
        <p>Tell us what you want to practice. You can add microphone access later; typed practice is always available.</p>
      </header>
      <form onSubmit={submit}>
        <label>Career role<select value={profile.careerRole} onChange={(event) => update("careerRole", event.target.value)}>{roles.map((role) => <option key={role}>{role}</option>)}</select></label>
        <label>Seniority<select value={profile.seniority} onChange={(event) => update("seniority", event.target.value)}>{seniorities.map((value) => <option key={value}>{value}</option>)}</select></label>
        <label>Technologies<input value={profile.technologies.join(", ")} onChange={(event) => update("technologies", event.target.value.split(",").map((value) => value.trim()).filter(Boolean))} placeholder="Java, Spring, React" /></label>
        <label>English level<select value={profile.englishLevel} onChange={(event) => update("englishLevel", event.target.value)}>{englishLevels.map((value) => <option key={value}>{value}</option>)}</select></label>
        <label>Goals<textarea required minLength={1} maxLength={1000} value={profile.goals} onChange={(event) => update("goals", event.target.value)} placeholder="What do you want to communicate more clearly?" /></label>
        <fieldset><legend>Practice preference</legend>{(["TYPED", "VOICE", "BOTH"] as const).map((value) => <label className="radio" key={value}><input type="radio" name="practiceMode" checked={profile.preferredPracticeMode === value} onChange={() => update("preferredPracticeMode", value)} />{value === "TYPED" ? "Typing" : value === "VOICE" ? "Speaking" : "Both"}</label>)}</fieldset>
        <p className="optional">Microphone setup is optional. You can skip it and continue with typed practice.</p>
        {error && <div aria-live="assertive" className="error" role="alert">{error}</div>}
        <button disabled={state === "saving"} type="submit">{state === "saving" ? "Saving…" : state === "saved" ? "Saved · Continue" : "Save and continue"}</button>
      </form>
      <TypedPracticeDraft onEvaluate={evaluateAnswer} />
      <PracticeEntry />
      <ProgressDashboard />
      <PracticeHistory />
      <VoiceConsent onTranscriptApproved={evaluateAnswer} />
    </main>
  );
}
