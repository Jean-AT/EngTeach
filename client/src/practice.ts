import type { Mode, PracticeAttempt, Profile, Question } from "./api";

export function label(value: string) {
  return value.toLowerCase().split("_").map(word => {
    if (word === "qa") return "QA";
    if (word === "devops") return "DevOps";
    if (word === "fullstack") return "Full Stack";
    return word.charAt(0).toUpperCase() + word.slice(1);
  }).join(" ");
}

export function textMode(mode: Mode) {
  return mode === "VOICE" ? "Voice" : "Typed";
}

export function day(date: Date) {
  return Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 86400000;
}

export function todayCount(attempts: PracticeAttempt[]) {
  return attempts.filter(a => day(new Date(a.submittedAt)) === day(new Date())).length;
}

export function orderQuestions(questions: Question[], profile: Profile, history: PracticeAttempt[], today = day(new Date())) {
  const technologies = profile.technologies.map(value => value.toLowerCase());
  const recency = new Map(history.map((a, index) => [a.questionId, index]).reverse() as [string, number][]);
  function relevance(question: Question) {
    return (technologies.includes(question.technology.toLowerCase()) ? 4 : 0)
      + (profile.careerRole === question.role ? 2 : 0)
      + (profile.seniority === question.seniority ? 1 : 0);
  }
  const ranked = [...questions].sort((a, b) => relevance(b) - relevance(a));
  const unseen = ranked.filter(q => !recency.has(q.id));
  const previous = ranked.filter(q => recency.has(q.id))
    .sort((a, b) => recency.get(b.id)! - recency.get(a.id)!);
  // Rotate a short, relevant set each local day, then offer the least recently answered.
  const matches = unseen.filter(q => relevance(q) > 0);
  const pool = unseen.slice(0, Math.min(5, matches.length || unseen.length));
  const offset = pool.length ? today % pool.length : 0;
  return [...pool.slice(offset), ...pool.slice(0, offset), ...unseen.slice(pool.length), ...previous];
}

export const sessionKey = (learnerId: string) => "engteach.session." + learnerId;
export const draftKey = (sessionId: string) => "engteach.draft." + sessionId;
