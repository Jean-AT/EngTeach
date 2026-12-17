export type Profile = {
  learnerId?: string;
  careerRole: string;
  seniority: string;
  technologies: string[];
  englishLevel: string;
  goals: string;
  preferredPracticeMode: "TYPED" | "VOICE" | "BOTH";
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
