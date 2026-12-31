import type { PracticeAttempt } from "./api";

export const dimensions = {
  grammar: "Grammar", clarity: "Clarity", relevance: "Relevance", technicalCommunication: "Technical communication",
} as const;
export type Dimension = keyof typeof dimensions;
export const scoreDimensions = Object.keys(dimensions) as Dimension[];
// EvaluationRubric defines 3/5 as competent. Each skill qualifies independently.
export const competentScore = 3;

const failureMessages = {
  TIMEOUT: "The AI coach took too long to respond.",
  AUTHENTICATION: "NVIDIA rejected the server’s API key. Check the key before retrying.",
  ACCESS_DENIED: "NVIDIA denied access. Check the server’s model permissions before retrying.",
  RATE_LIMIT: "The request limit was reached. Wait a minute before retrying.",
  MODEL_UNAVAILABLE: "The configured AI model could not be found.",
  INVALID_RESPONSE: "The AI coach returned an incomplete or invalid evaluation.",
  NETWORK: "EngTeach couldn’t connect to the AI coach.",
  PROVIDER_ERROR: "The AI service couldn’t complete this evaluation.",
} as const;
type Score = { value: number; rationale: string };
export type ModelResult = Record<Dimension, Score> & {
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
  failure?: keyof typeof failureMessages | null;
  result: ModelResult | null;
  notes: Notes;
  trace: { promptVersion: string; modelVersion: string | null };
};

export function localNotesReason(feedback: Feedback) {
  if (feedback.status === "AI_NOT_CONFIGURED") return "AI scoring was offline when these notes were saved.";
  return (feedback.failure && failureMessages[feedback.failure]) || "The AI coach didn’t return a usable evaluation.";
}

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

export function practiceAreas(result: ModelResult) {
  return scoreDimensions.filter(key => {
    const { value } = result[key];
    return Number.isInteger(value) && value >= 0 && value < competentScore;
  }).sort((a, b) => result[a].value - result[b].value);
}
