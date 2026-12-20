import type { PracticeAttempt } from "./api";

export const dimensions = {
  grammar: "Grammar", clarity: "Clarity", relevance: "Relevance", technicalCommunication: "Technical communication",
} as const;
type Score = { value: number; rationale: string };
export type ModelResult = Record<keyof typeof dimensions, Score> & {
  strengths: string[];
  improvements: string[];
  improvedAnswer: string;
};
export type Notes = {
  wordCount: number;
  sentenceCount: number;
  fillerPhrases: string[];
  hasStructure: boolean;
  observations: string[];
  improvements: string[];
  outline: string;
  checkpoints: string[];
};
export type Feedback = {
  status: "COMPLETE" | "AI_NOT_CONFIGURED" | "RETRYABLE_AI_UNAVAILABLE";
  result: ModelResult | null;
  notes: Notes;
  trace: { promptVersion: string; modelVersion: string | null };
};

export function readFeedback(attempt: PracticeAttempt): Feedback | null {
  if (!attempt.evaluationResultJson) return null;
  try {
    const data = JSON.parse(attempt.evaluationResultJson);
    return data?.notes?.observations && data.notes.checkpoints ? data as Feedback : null;
  } catch {
    return null;
  }
}

export function overall(result: ModelResult) {
  return (result.grammar.value + result.relevance.value + result.clarity.value + result.technicalCommunication.value) / 4;
}
