import { useState } from "react";
import type { PracticeAttempt, Profile, Question } from "../api";
import { day, label, todayCount } from "../practice";

type Props = {
  questions: Question[];
  history: PracticeAttempt[];
  profile: Profile;
  resume?: Question;
  onStart: (question: Question) => void;
  onHistory: () => void;
  busy: boolean;
};

export function QuestionDetails({ question }: { question: Question }) {
  return <div className="tags">
    <span>{label(question.category)}</span><span>{label(question.difficulty)}</span><span>{question.technology}</span>
  </div>;
}

function ThisWeek({ history, onHistory, busy }: Pick<Props, "history" | "onHistory" | "busy">) {
  const today = day(new Date());
  const days = new Set(history.map(a => day(new Date(a.submittedAt))));
  const week = Array.from({ length: 7 }, (_, index) => today - 6 + index);
  const count = todayCount(history);
  return <aside className="panel week">
    <p className="eyebrow">Last 7 days</p>
    <h2>{count} {count === 1 ? "answer" : "answers"} today</h2>
    <div className="days">
      {week.map(date => {
        const value = new Date(date * 86400000);
        const active = days.has(date);
        return <div className={date === today ? "today" : ""} key={date} aria-label={
          value.toLocaleDateString("en", { timeZone: "UTC" }) + (active ? " practiced" : " no attempts")
        }>
          {value.toLocaleDateString("en", { weekday: "narrow", timeZone: "UTC" })}
          <span className={active ? "done" : ""}>{active ? "✓" : value.getUTCDate()}</span>
        </div>;
      })}
    </div>
    <button className="link" onClick={onHistory} disabled={busy}>View practice history <span aria-hidden="true">→</span></button>
  </aside>;
}

export default function PracticeEntry({ questions, history, profile, resume, onStart, onHistory, busy }: Props) {
  const [offset, setOffset] = useState(0);
  const [difficulty, setDifficulty] = useState("");
  const [category, setCategory] = useState("");
  const [search, setSearch] = useState("");
  const [limit, setLimit] = useState(6);
  const recommendations = questions.filter(q => questions.length === 1 || q.id !== resume?.id);
  const suggested = recommendations[offset % recommendations.length];
  const answered = new Set(history.map(a => a.questionId));
  const visible = questions.filter(q =>
    (!difficulty || difficulty === q.difficulty) && (!category || category === q.category)
    && [q.prompt, q.technology, label(q.role)].join(" ").toLowerCase().includes(search.trim().toLowerCase()));
  const matchingTechnology = profile.technologies.some(t => t.toLowerCase() === suggested.technology.toLowerCase());
  const reason = matchingTechnology ? "Matches your interest in " + suggested.technology
    : profile.careerRole === suggested.role ? "Suggested for your " + label(profile.careerRole).toLowerCase() + " interview"
    : answered.has(suggested.id) ? "Revisit a previous question" : "A new topic to practice";

  return <>
    <div className="section-title">
      <div><p className="eyebrow">{new Date().toLocaleDateString("en", { weekday: "long", month: "long", day: "numeric" })}</p>
        <h1>Today’s practice</h1></div>
    </div>
    {resume && <div className="resume row">
      <div><p className="eyebrow">In progress</p><strong>{resume.prompt}</strong></div>
      <button className="outline" disabled={busy} onClick={() => onStart(resume)}>Resume practice</button>
    </div>}
    <div className="home-grid">
      <article className="hero">
        <p className="eyebrow">Recommended for you</p>
        <QuestionDetails question={suggested} />
        <h2>{suggested.prompt}</h2>
        <p>{reason}.</p>
        <div className="actions">
          <button className="white" onClick={() => onStart(suggested)} disabled={busy}>
            {resume?.id === suggested.id ? "Continue question" : "Start practice"} <span aria-hidden="true">→</span>
          </button>
          {recommendations.length > 1 && <button className="ghost" onClick={() => setOffset(offset + 1)} disabled={busy}>Another question</button>}
        </div>
      </article>
      <ThisWeek history={history} onHistory={onHistory} busy={busy} />
    </div>
    <section className="library" aria-labelledby="library-heading">
      <div className="section-title">
        <h2 id="library-heading">Question library <span className="count">{questions.length}</span></h2>
        <small>{answered.size} questions practiced</small>
      </div>
      <div className="filters">
        <input type="search" aria-label="Search questions" value={search} placeholder="Search by question, technology or role"
          onChange={e => { setSearch(e.target.value); setLimit(6); }} />
        <select aria-label="Category" value={category} onChange={e => { setCategory(e.target.value); setLimit(6); }}>
          <option value="">All categories</option>
          {[...new Set(questions.map(q => q.category))].sort().map(value => <option key={value} value={value}>{label(value)}</option>)}
        </select>
        <select aria-label="Difficulty" value={difficulty} onChange={e => { setDifficulty(e.target.value); setLimit(6); }}>
          <option value="">All levels</option>
          {["EASY", "MEDIUM", "HARD"].map(value => <option key={value} value={value}>{label(value)}</option>)}
        </select>
      </div>
      <div className="list panel">
        {visible.slice(0, limit).map(q => <article className="row" key={q.id}>
          <div><QuestionDetails question={q} /><h3>{q.prompt}</h3>
            {answered.has(q.id) && <small>Previously answered</small>}</div>
          <button className="outline" disabled={busy} onClick={() => onStart(q)}>{q.id === resume?.id ? "Continue" : "Start"}</button>
        </article>)}
        {!visible.length && <div className="empty"><p role="status">No questions match these filters.</p>
          <button className="link" onClick={() => { setCategory(""); setSearch(""); setDifficulty(""); }}>Clear filters</button></div>}
      </div>
      {visible.length > limit && <button className="outline more" onClick={() => setLimit(limit + 6)}>
        Show more questions ({visible.length - limit} left)</button>}
    </section>
  </>;
}
