import { ReactNode, useEffect, useState } from "react";
import {
  ApiError, Capabilities, getFeedback, loadHistory, loadQuestions, messageOf, Mode, PracticeAttempt,
  Profile, Question, resumeSession, retrySession, savedAttempt, Session, startSession, submitAnswer,
} from "../api";
import { draftKey, orderQuestions, sessionKey } from "../practice";
import { readFeedback } from "../feedback";
import PracticeEntry from "./PracticeEntry";
import PracticeHistory from "./PracticeHistory";
import FeedbackPanel from "./FeedbackPanel";
import ProfileForm from "./ProfileForm";
import PracticeAnswer from "./PracticeAnswer";

type View =
  | { page: "Practice" | "History" | "Profile" }
  | { page: "Answer"; session: Session; question: Question }
  | { page: "Feedback"; attempt: PracticeAttempt; audio?: Blob };
type Props = {
  profile: Profile;
  config: Capabilities;
  onProfile: (profile: Profile) => void;
  onSignOut: () => void;
  initialNotice: string;
  brand: ReactNode;
};

export default function Workspace({ profile, onProfile, onSignOut, initialNotice, config, brand }: Props) {
  const [view, setView] = useState<View>({ page: "Practice" });
  const [questions, setQuestions] = useState<Question[]>([]);
  const [history, setHistory] = useState<PracticeAttempt[]>([]);
  const [active, setActive] = useState<Session | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [reload, setReload] = useState(0);
  const [busy, setBusy] = useState("");
  const [notice, setNotice] = useState(initialNotice);
  const [error, setError] = useState("");
  const key = sessionKey(profile.learnerId);

  useEffect(() => {
    let current = true;
    setLoading(true);
    setLoadError("");
    async function load() {
      const previous = localStorage.getItem(key) ?? localStorage.getItem("engteach.activeSessionId");
      const [catalog, attempts, resumed] = await Promise.allSettled([
        loadQuestions(), loadHistory(), previous ? resumeSession(previous) : Promise.resolve(null),
      ]);
      if (!current) return;
      const issues: string[] = [];
      if (catalog.status === "fulfilled") setQuestions(catalog.value);
      else issues.push("Questions couldn’t load. " + messageOf(catalog.reason));
      if (attempts.status === "fulfilled") setHistory(attempts.value);
      else issues.push("History couldn’t load. " + messageOf(attempts.reason));
      if (resumed.status === "fulfilled" && resumed.value?.status === "IN_PROGRESS") {
        const session = resumed.value;
        setActive(session);
        localStorage.setItem(key, session.sessionId);
        localStorage.setItem(key + "." + session.questionId, session.sessionId);
      } else if (resumed.status === "rejected" && resumed.reason?.status !== 404) {
        issues.push("Couldn’t restore your practice. " + messageOf(resumed.reason));
      } else {
        setActive(null);
        localStorage.removeItem(key);
      }
      if (previous && previous === localStorage.getItem("engteach.activeSessionId") && resumed.status === "fulfilled") {
        localStorage.removeItem("engteach.activeSessionId");
      }
      setLoadError(issues.join(" "));
      setLoading(false);
    }
    load();
    return () => { current = false; };
  }, [key, reload]);

  useEffect(() => {
    window.scrollTo(0, 0);
    document.querySelector<HTMLElement>("main")?.focus({ preventScroll: true });
  }, [view.page]);

  const ordered = orderQuestions(questions, profile, history);
  const resume = questions.find(q => q.id === active?.questionId);
  const selected = view.page === "Answer" ? "Practice" : view.page === "Feedback" ? "History" : view.page;
  const locked = Boolean(busy);

  function go(next: View, message = "") {
    setView(next);
    setError("");
    setNotice(message);
  }

  async function run(message: string, action: () => Promise<void>) {
    if (locked) return;
    setBusy(message);
    setError("");
    setNotice("");
    try {
      await action();
    } catch (cause) {
      setError(messageOf(cause));
    } finally {
      setBusy("");
    }
  }

  function begin(question: Question, retry?: PracticeAttempt) {
    return run("Opening your question…", async () => {
      const previous = localStorage.getItem(key + "." + question.id);
      let session: Session | undefined;
      if (previous) {
        try {
          const current = await resumeSession(previous);
          if (current.status === "IN_PROGRESS" && current.questionId === question.id
              && (!retry || current.parentSessionId === retry.sessionId)) session = current;
        } catch (cause) {
          if (!(cause instanceof ApiError && cause.status === 404)) throw cause;
        }
      }
      const resumed = Boolean(session);
      session ??= retry ? await retrySession(retry.sessionId)
        : await startSession(question.id, profile.preferredPracticeMode === "VOICE" ? "VOICE" : "TYPED");
      localStorage.setItem(key, session.sessionId);
      localStorage.setItem(key + "." + question.id, session.sessionId);
      setActive(session);
      go({ page: "Answer", session, question }, resumed ? "Practice resumed." : "");
    });
  }

  function remember(attempt: PracticeAttempt) {
    setHistory(items => [attempt, ...items.filter(item => item.attemptId !== attempt.attemptId)]
      .sort((a, b) => Date.parse(b.submittedAt) - Date.parse(a.submittedAt)));
  }

  async function evaluate(attempt: PracticeAttempt, audio?: Blob, retry = false) {
    setBusy(config.nvidiaConfigured ? "Your answer is saved. Waiting for AI coaching…" : "Preparing local practice notes…");
    const evaluated = await getFeedback(attempt.sessionId, retry);
    remember(evaluated);
    const feedback = readFeedback(evaluated);
    const message = feedback?.result ? "AI coaching is ready." : feedback ? "Local practice notes are ready." : "Feedback is pending.";
    go({ page: "Feedback", attempt: evaluated, audio }, message + " Your answer is saved in History.");
  }

  function answer(session: Session, text: string, mode: Mode, audio?: Blob, duration?: number) {
    return run("Saving your answer…", async () => {
      let attempt: PracticeAttempt;
      try {
        attempt = await submitAnswer(session.sessionId, text, mode, duration);
      } catch (cause) {
        if (!(cause instanceof ApiError && cause.status === 409)) throw cause;
        // A lost response can leave a saved attempt on the server. Never submit a second copy.
        attempt = await savedAttempt(session.sessionId);
        if (attempt.answerText !== text) {
          remember(attempt);
          throw new ApiError(409, "Another answer was already saved. Copy your current text and open History to retry this question.");
        }
      }
      remember(attempt);
      localStorage.removeItem(key);
      localStorage.removeItem(key + "." + session.questionId);
      localStorage.removeItem(draftKey(session.sessionId));
      setActive(null);
      go({ page: "Feedback", attempt, audio }, "Your answer is saved.");
      await evaluate(attempt, audio);
    });
  }

  return <>
    <header className="top"><div className="wrap">
      {brand}
      <nav aria-label="Main">
        {(["Practice", "History", "Profile"] as const).map(page =>
          <button key={page} aria-current={selected === page ? "page" : undefined} disabled={locked}
            onClick={() => go({ page })}>{page}</button>)}
      </nav>
    </div></header>
    <main className="wrap" tabIndex={-1}>
      {busy && <p className="loading status" role="status">{busy}</p>}
      {!busy && notice && <p className="success status" role="status">{notice}</p>}
      {error && <div className="error status" role="alert">{error}</div>}
      {view.page === "Profile" ? <ProfileForm profile={profile} onSignOut={onSignOut} onCancel={() => go({ page: "Practice" })}
        onSaved={saved => { onProfile(saved); go({ page: "Practice" }, "Profile updated. Your recommendations are ready."); }} />
        : loading ? <p className="loading" role="status">Loading your questions and practice history…</p>
        : <>
          {loadError && <div className="error row" role="alert"><span>{loadError}</span>
            <button className="outline" disabled={locked} onClick={() => setReload(reload + 1)}>Try again</button></div>}
          {view.page === "Practice" && (questions.length ?
            <PracticeEntry questions={ordered} profile={profile} history={history} resume={resume}
              onHistory={() => go({ page: "History" })} onStart={q => begin(q)} busy={locked} />
            : !loadError && <div className="panel empty"><h1>No questions available yet</h1>
              <button onClick={() => setReload(reload + 1)}>Reload questions</button></div>)}
          {view.page === "Answer" && <PracticeAnswer key={view.session.sessionId} question={view.question}
            session={view.session} busy={locked} aiEnabled={config.nvidiaConfigured}
            onBack={() => go({ page: "Practice" })}
            onSubmit={(text, mode, audio, duration) => answer(view.session, text, mode, audio, duration)} />}
          {view.page === "History" && <PracticeHistory learnerId={profile.learnerId} history={history}
            onPractice={() => go({ page: "Practice" })} onOpen={attempt => go({ page: "Feedback", attempt })} />}
          {view.page === "Feedback" && <FeedbackPanel attempt={view.attempt}
            previous={history.find(item => item.sessionId === view.attempt.parentSessionId)}
            audio={view.audio} onDelete={() => setView({ ...view, audio: undefined })}
            busy={locked} aiEnabled={config.nvidiaConfigured}
            onEvaluate={() => run("Preparing feedback…", () => evaluate(view.attempt, view.audio, true))}
            onRetry={() => {
              const question = questions.find(q => q.id === view.attempt.questionId);
              if (question) begin(question, view.attempt);
              else go({ page: "Practice" }, "Choose another question from the library.");
            }}
            onNext={() => {
              const next = ordered.find(q => q.id !== view.attempt.questionId);
              if (next) begin(next);
              else go({ page: "Practice" });
            }}
            onBrowse={() => go({ page: "Practice" })} />}
        </>}
    </main>
  </>;
}
