import { FormEvent, useState } from "react";
import { ApiError, Preferences, Profile, messageOf, previousProfile, saveProfile } from "../api";
import { label } from "../practice";

const defaults: Preferences = {
  careerRole: "BACKEND_ENGINEER", seniority: "JUNIOR", technologies: [],
  englishLevel: "B1", goals: "", preferredPracticeMode: "TYPED",
};
const roles = ["BACKEND_ENGINEER", "FRONTEND_ENGINEER", "FULLSTACK_ENGINEER", "DATA_ENGINEER", "DEVOPS_ENGINEER", "QA_ENGINEER", "PRODUCT_MANAGER", "OTHER"];
const levels = ["STUDENT", "JUNIOR", "MID", "SENIOR", "LEAD"];
const modes = { TYPED: "Typing", VOICE: "Speaking", BOTH: "Either" };

type Props = {
  profile: Profile | null;
  canRestore?: boolean;
  onSaved: (profile: Profile) => void;
  onCancel?: () => void;
  onSignOut: () => void;
};

export default function ProfileForm({ profile, canRestore, onSaved, onCancel, onSignOut }: Props) {
  const [form, setForm] = useState<Preferences>(profile ?? defaults);
  const [technologies, setTechnologies] = useState(form.technologies.join(", "));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [restore, setRestore] = useState<"ready" | "loading" | "loaded" | "empty">("ready");

  async function restoreProfile() {
    setRestore("loading");
    setError("");
    try {
      const previous = await previousProfile();
      setForm(previous);
      setTechnologies(previous.technologies.join(", "));
      setRestore("loaded");
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 404) setRestore("empty");
      else {
        setError(messageOf(cause));
        setRestore("ready");
      }
    }
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    const tags = Array.from(new Set(technologies.split(",").map(value => value.trim()).filter(Boolean)));
    if (!tags.length || tags.length > 20 || tags.some(value => value.length > 80)) {
      setError("Enter 1 to 20 technologies separated by commas, up to 80 characters each.");
      document.getElementById("technologies")?.focus();
      return;
    }
    if (!form.goals.trim()) {
      setError("Add a practice goal to continue.");
      document.getElementById("goals")?.focus();
      return;
    }
    setSaving(true);
    setError("");
    try {
      onSaved(await saveProfile({
        careerRole: form.careerRole, seniority: form.seniority, englishLevel: form.englishLevel,
        preferredPracticeMode: form.preferredPracticeMode, technologies: tags, goals: form.goals.trim(),
      }, Boolean(profile)));
    } catch (cause) {
      setError(messageOf(cause));
      setSaving(false);
    }
  }

  return <section className="narrow">
    <p className="eyebrow">{profile ? "Preferences" : "Your practice profile"}</p>
    <h1>{profile ? "Edit your profile" : "What are you preparing for?"}</h1>
    <p className="lead">We use your role and tools to suggest English interview questions. You can change these choices later.</p>
    {canRestore && <div className="resume row" role="status">
      {restore === "loaded" ? "Previous profile loaded. Review the fields and save to keep these preferences."
        : restore === "empty" ? "There was no saved profile on the previous server. Fill in your preferences below."
        : restore === "loading" ? "Looking up your previous profile…"
        : <>Already set this up on the previous pilot? Restore it before filling in the form.
          <button className="outline" disabled={saving} onClick={restoreProfile}>Restore previous profile</button></>}
    </div>}
    <form className="panel stack" onSubmit={submit}>
      <div className="pair">
        <label>Career role<select value={form.careerRole} onChange={e => setForm({ ...form, careerRole: e.target.value })}>
          {roles.map(role => <option key={role} value={role}>{label(role)}</option>)}
        </select></label>
        <label>Seniority<select value={form.seniority} onChange={e => setForm({ ...form, seniority: e.target.value })}>
          {levels.map(level => <option key={level} value={level}>{label(level)}</option>)}
        </select></label>
      </div>
      <div className="pair">
        <label>Technologies<input id="technologies" required value={technologies} placeholder="Java, Spring, React"
          onChange={e => setTechnologies(e.target.value)} /><small>Separate each technology with a comma.</small></label>
        <label>English level<select value={form.englishLevel} onChange={e => setForm({ ...form, englishLevel: e.target.value })}>
          {["A1", "A2", "B1", "B2", "C1", "C2"].map(level => <option key={level}>{level}</option>)}
        </select></label>
      </div>
      <label>Practice goal<textarea id="goals" rows={3} required maxLength={1000} value={form.goals}
        onChange={e => setForm({ ...form, goals: e.target.value })} placeholder="I want to explain my design decisions in English." /></label>
      <fieldset>
        <legend>How do you want to answer?</legend>
        <div className="choices">{(Object.keys(modes) as Array<keyof typeof modes>).map(mode =>
          <label className="check" key={mode}><input type="radio" name="mode" checked={form.preferredPracticeMode === mode}
            onChange={() => setForm({ ...form, preferredPracticeMode: mode })} />{modes[mode]}</label>)}</div>
        <small>You can switch during practice. Recording always requires your permission.</small>
      </fieldset>
      {error && <div className="error" role="alert">{error}</div>}
      <div className="actions">
        <button type="submit" disabled={saving || restore === "loading"}>{saving ? "Saving your profile…" : profile ? "Save changes" : "Save and choose a question"}</button>
        {onCancel && <button type="button" className="outline" onClick={onCancel} disabled={saving}>Cancel</button>}
        <button type="button" className="link" disabled={saving} onClick={onSignOut}>Switch participant</button>
      </div>
    </form>
  </section>;
}
