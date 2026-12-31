export type Mode = "TYPED" | "VOICE";
export type Preferences = {
  careerRole: string;
  seniority: string;
  technologies: string[];
  englishLevel: string;
  goals: string;
  preferredPracticeMode: Mode | "BOTH";
};
export type Profile = Preferences & { learnerId: string };
export type Capabilities = { pilotEnabled: boolean; nvidiaConfigured: boolean };
export type Question = {
  id: string;
  prompt: string;
  category: string;
  role: string;
  seniority: string;
  technology: string;
  difficulty: string;
  expectedCompetencies: string[];
  answerGuidance: string;
  practiceMode: Mode | "BOTH";
};
export type Session = {
  sessionId: string;
  questionId: string;
  practiceMode: Mode | "BOTH";
  status: "IN_PROGRESS" | "SUBMITTED" | "COMPLETED" | "ABANDONED";
  attemptNumber: number;
  parentSessionId: string | null;
};
export type PracticeAttempt = {
  attemptId: string;
  sessionId: string;
  questionId: string;
  parentSessionId: string | null;
  attemptNumber: number;
  answerText: string;
  evaluationStatus: "PENDING" | "COMPLETED" | "FAILED";
  submittedAt: string;
  rubricVersion: string;
  evaluationResultJson: string | null;
  questionPrompt: string;
  questionCategory: string;
  practiceMode: Mode;
  durationMillis: number | null;
};

export class ApiError extends Error {
  constructor(public status: number, message: string, public code?: string) {
    super(message);
  }
}

export const apiBase = (import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "") + "/api/v1";
export const identityKey = "engteach.identityToken";

export function messageOf(error: unknown) {
  return error instanceof ApiError ? error.message : "Something went wrong. Please try again.";
}

async function request<T>(path: string, method = "GET", data?: unknown, token = localStorage.getItem(identityKey)): Promise<T> {
  let response: Response;
  try {
    response = await fetch(apiBase + path, {
      method,
      headers: {
        ...(data ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: "Bearer " + token } : {}),
      },
      body: data ? JSON.stringify(data) : undefined,
      signal: AbortSignal.timeout(path.includes("/feedback") ? 75000 : 15000),
    });
  } catch (error) {
    throw new ApiError(0, error instanceof DOMException && error.name === "TimeoutError"
      ? "The server took too long to respond. Please try again."
      : "We lost the connection to EngTeach. Check that the server is running and try again.");
  }
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    const details = body?.violations?.map((item: { field: string; message: string }) =>
      item.field + " " + item.message).join(". ");
    const message = response.status === 401 ? "This access token is no longer valid. Sign in again."
      : response.status >= 500 ? "The practice service is temporarily unavailable. Please try again."
      : details || body?.message || "The request could not be completed. Please try again.";
    throw new ApiError(response.status, message, body?.code);
  }
  if (!body) throw new ApiError(0, "An unexpected response came back from EngTeach. Please retry.");
  return body as T;
}

export const capabilities = () => request<Capabilities>("/system/status", "GET", undefined, null);
export const startParticipant = () => request<{ token: string }>("/pilot/participants", "POST", undefined, null);
export const previousProfile = () => request<Profile>("/pilot/previous-profile");

export async function loadProfile(token: string): Promise<Profile | null> {
  try {
    return await request<Profile>("/learner/profile", "GET", undefined, token);
  } catch (error) {
    if (error instanceof ApiError && error.code === "RESOURCE_NOT_FOUND") return null;
    throw error;
  }
}

export const saveProfile = (profile: Preferences, existing: boolean) =>
  request<Profile>("/learner/profile", existing ? "PUT" : "POST", profile);

export async function loadQuestions() {
  return (await request<{ items: Question[] }>("/questions")).items;
}

export const startSession = (questionId: string, practiceMode: Mode) =>
  request<Session>("/sessions", "POST", { questionId, practiceMode });
export const resumeSession = (id: string) => request<Session>("/sessions/" + encodeURIComponent(id));
export const retrySession = (id: string) => request<Session>("/sessions/" + id + "/retries", "POST");
export const submitAnswer = (id: string, text: string, practiceMode: Mode, durationMillis?: number) =>
  request<PracticeAttempt>("/sessions/" + id + "/answers", "POST", { text, practiceMode, durationMillis });
export const getFeedback = (id: string, retryAi = false) =>
  request<PracticeAttempt>("/sessions/" + id + "/feedback" + (retryAi ? "?retryAi=true" : ""), "POST");
export const loadHistory = () => request<PracticeAttempt[]>("/sessions/history");
export const savedAttempt = (id: string) => request<PracticeAttempt>("/sessions/" + id + "/feedback");
