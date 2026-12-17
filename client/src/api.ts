export type Profile = {
  learnerId?: string;
  careerRole: string;
  seniority: string;
  technologies: string[];
  englishLevel: string;
  goals: string;
  preferredPracticeMode: "TYPED" | "VOICE" | "BOTH";
};

export type Question = {
  id: string;
  prompt: string;
  category: string;
  role: string;
  seniority: string;
  technology: string;
  difficulty: string;
  expectedCompetencies: string[];
  practiceMode: "TYPED" | "VOICE" | "BOTH";
};

export type Session = {
  sessionId: string;
  questionId: string;
  practiceMode: "TYPED" | "VOICE" | "BOTH";
  status: "IN_PROGRESS" | "COMPLETED" | "ABANDONED";
  attemptNumber: number;
};

export type PracticeAttempt = {
  attemptId: string;
  sessionId: string;
  answerText: string;
  evaluationStatus: string;
  submittedAt: string;
  rubricVersion: string;
  evaluationResultJson: string | null;
  questionPrompt?: string;
  questionCategory?: string;
  practiceMode?: string;
};

type ApiError = {
  code?: string;
  message?: string;
  violations?: Array<{ field: string; message: string }>;
};

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

function token(): string | null {
  return window.localStorage.getItem("engteach.identityToken");
}

async function request<T>(path: string, options: RequestInit = {}): Promise<{ status: number; body: T }> {
  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(token() ? { Authorization: `Bearer ${token()}` } : {}),
      ...options.headers,
    },
  });
  const body = (await response.json()) as T;
  return { status: response.status, body };
}

export async function loadProfile(): Promise<Profile | null> {
  const result = await request<Profile | ApiError>("/api/v1/learner/profile");
  if (result.status === 404) return null;
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to load profile");
  return result.body as Profile;
}

export async function saveProfile(profile: Profile, existing: boolean): Promise<Profile> {
  const result = await request<Profile | ApiError>("/api/v1/learner/profile", {
    method: existing ? "PUT" : "POST",
    body: JSON.stringify(profile),
  });
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to save profile");
  return result.body as Profile;
}

export async function loadQuestions(filters: { role?: string; seniority?: string; technology?: string } = {}): Promise<Question[]> {
  const query = new URLSearchParams(filters).toString();
  const result = await request<{ items: Question[] }>(`/api/v1/questions${query ? `?${query}` : ""}`);
  if (result.status >= 400) throw new Error("Unable to load questions");
  return result.body.items;
}

export async function startSession(questionId: string, practiceMode: Session["practiceMode"]): Promise<Session> {
  const result = await request<Session | ApiError>("/api/v1/sessions", {
    method: "POST",
    body: JSON.stringify({ questionId, practiceMode }),
  });
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to start practice");
  return result.body as Session;
}

export async function resumeSession(sessionId: string): Promise<Session> {
  const result = await request<Session | ApiError>(`/api/v1/sessions/${sessionId}`);
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to resume practice");
  return result.body as Session;
}

export async function submitAnswer(sessionId: string, text: string): Promise<{ attemptId: string; evaluationStatus: string }> {
  const result = await request<{ attemptId: string; evaluationStatus: string } | ApiError>(`/api/v1/sessions/${sessionId}/answers`, {
    method: "POST",
    body: JSON.stringify({ text }),
  });
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to submit answer");
  return result.body as { attemptId: string; evaluationStatus: string };
}

export async function loadHistory(sessionId: string): Promise<PracticeAttempt[]> {
  const result = await request<PracticeAttempt[] | ApiError>(`/api/v1/sessions/${sessionId}/history`);
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to load progress");
  return result.body as PracticeAttempt[];
}

export async function retrySession(sessionId: string): Promise<Session> {
  const result = await request<Session | ApiError>(`/api/v1/sessions/${sessionId}/retries`, { method: "POST" });
  if (result.status >= 400) throw new Error((result.body as ApiError).message ?? "Unable to retry practice");
  return result.body as Session;
}
