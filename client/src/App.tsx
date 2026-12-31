import { FormEvent, useEffect, useState } from "react";
import { ApiError, capabilities, Capabilities, identityKey, loadProfile, messageOf, Profile, startParticipant } from "./api";
import ProfileForm from "./components/ProfileForm";
import Workspace from "./components/Workspace";

function Brand() {
  return <div className="brand">
    <svg viewBox="0 0 36 36" width="34" height="34" fill="none" aria-hidden="true">
      <rect width="36" height="36" rx="11" fill="currentColor" />
      <path d="M10 12h16m-16 6h11m-11 6h7" stroke="white" strokeWidth="3" strokeLinecap="round" />
      <path d="m22 24 2 2 4-5" stroke="#a8ffde" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
    EngTeach
  </div>;
}

type Page = "loading" | "access" | "onboarding" | "workspace" | "unavailable";

export default function App() {
  const [page, setPage] = useState<Page>("loading");
  const [config, setConfig] = useState<Capabilities>();
  const [profile, setProfile] = useState<Profile | null>(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [canRestore, setCanRestore] = useState(false);
  const [busy, setBusy] = useState(false);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let active = true;
    async function initialize() {
      setPage("loading");
      setError("");
      try {
        const info = await capabilities();
        if (!active) return;
        setConfig(info);
        const token = localStorage.getItem(identityKey);
        if (!token) {
          setPage("access");
          return;
        }
        const saved = await loadProfile(token);
        if (!active) return;
        setCanRestore(!saved && info.pilotEnabled && import.meta.env.VITE_PILOT_PROFILE_IMPORT === "true");
        setProfile(saved);
        setPage(saved ? "workspace" : "onboarding");
      } catch (cause) {
        if (!active) return;
        setError(messageOf(cause));
        setPage(cause instanceof ApiError && cause.status === 401 ? "access" : "unavailable");
      }
    }
    initialize();
    return () => { active = false; };
  }, [reload]);

  useEffect(() => {
    function handleParticipantChange(event: StorageEvent) {
      if (event.key === identityKey || event.key === null) window.location.reload();
    }
    window.addEventListener("storage", handleParticipantChange);
    return () => window.removeEventListener("storage", handleParticipantChange);
  }, []);

  async function enter(event?: FormEvent<HTMLFormElement>) {
    event?.preventDefault();
    const supplied = event ? String(new FormData(event.currentTarget).get("token")).trim() : "";
    setError("");
    setNotice("");
    setBusy(true);
    try {
      if (event && !supplied) throw new ApiError(400, "Enter your access token.");
      const token = supplied || (await startParticipant()).token;
      const saved = supplied ? await loadProfile(token) : null;
      localStorage.setItem(identityKey, token);
      setCanRestore(Boolean(supplied && !saved && config?.pilotEnabled && import.meta.env.VITE_PILOT_PROFILE_IMPORT === "true"));
      setProfile(saved);
      setPage(saved ? "workspace" : "onboarding");
    } catch (cause) {
      setError(messageOf(cause));
    } finally {
      setBusy(false);
    }
  }

  function signOut() {
    if (!window.confirm("Switch participant? This clears access on this device. You will need your original access token to return. Saved answers stay in your history.")) return;
    localStorage.removeItem(identityKey);
    setProfile(null);
    setError("");
    setNotice("This browser is ready for another participant.");
    setPage("access");
  }

  if (page === "workspace" && profile && config) {
    return <Workspace profile={profile} onProfile={setProfile} config={config} brand={<Brand />}
      initialNotice={notice} onSignOut={signOut} />;
  }

  return <>
    <header className="top"><div className="wrap"><Brand /></div></header>
    <main className="wrap">
      {page === "loading" && <p className="loading" role="status">Opening your practice space…</p>}
      {page === "unavailable" && <section className="panel narrow stack">
        <h1>Couldn’t open practice</h1><p className="error" role="alert">{error}</p>
        <button onClick={() => setReload(reload + 1)}>Try again</button>
      </section>}
      {page === "access" && <section className="welcome narrow">
        <p className="eyebrow">English for interviews</p>
        <h1>Practice your next interview answer.</h1>
        <p className="lead">Choose a question for your role. Type or record your answer, get feedback, then try it again.</p>
        {notice && <p className="success" role="status">{notice}</p>}
        {error && <p className="error" role="alert">{error}</p>}
        {config?.pilotEnabled && <div className="panel stack">
          <div><h2>Start your practice</h2>
            <p>This browser will remember your profile and your answers. Use a separate browser profile for each participant.</p></div>
          <button onClick={() => enter()} disabled={busy}>Start as a new participant <span aria-hidden="true">→</span></button>
        </div>}
        <details open={!config?.pilotEnabled} className="access">
          <summary>I have an access token</summary>
          <form className="stack" onSubmit={enter}>
            <label>Access token<input name="token" type="password" required autoComplete="off" /></label>
            <button className="outline" type="submit" disabled={busy}>Continue</button>
          </form>
        </details>
        {busy && <p className="loading" role="status">Opening your profile…</p>}
      </section>}
      {page === "onboarding" && <ProfileForm profile={null} canRestore={canRestore} onSaved={saved => {
        setProfile(saved);
        setNotice("Profile saved. Choose a question to start practicing.");
        setPage("workspace");
        window.scrollTo(0, 0);
      }} onSignOut={signOut} />}
    </main>
  </>;
}
