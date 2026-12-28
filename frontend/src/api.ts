export interface UserProfile {
  id: string;
  email: string;
  name: string;
  role: string;
  createdAt: string;
}

export interface AccessTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

interface ApiErrorBody {
  code?: string;
  message?: string;
  fieldErrors?: Record<string, string>;
}

export class ApiRequestError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly code?: string,
    readonly fieldErrors?: Record<string, string>,
  ) {
    super(message);
    this.name = "ApiRequestError";
  }
}

const apiBaseUrl = (
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api"
).replace(/\/+$/, "");

async function request<T>(
  path: string,
  options: {
    method?: "GET" | "POST";
    body?: unknown;
    accessToken?: string;
  } = {},
): Promise<T> {
  const headers = new Headers();
  if (options.body !== undefined) {
    headers.set("Content-Type", "application/json");
  }
  if (options.accessToken) {
    headers.set("Authorization", `Bearer ${options.accessToken}`);
  }

  let response: Response;
  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      method: options.method ?? "GET",
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch {
    throw new ApiRequestError(
      "Couldn't reach the API. Check that the backend is running and try again.",
      0,
    );
  }

  let payload: unknown;
  try {
    payload = await response.json();
  } catch {
    payload = undefined;
  }

  if (!response.ok) {
    const body = isApiErrorBody(payload) ? payload : undefined;
    throw new ApiRequestError(
      body?.message || `The request failed (${response.status}).`,
      response.status,
      body?.code,
      body?.fieldErrors,
    );
  }

  if (payload === undefined) {
    throw new ApiRequestError("The API returned an invalid response.", response.status);
  }
  return payload as T;
}

function isApiErrorBody(value: unknown): value is ApiErrorBody {
  if (typeof value !== "object" || value === null) return false;
  const candidate = value as Record<string, unknown>;
  const fieldErrors = candidate.fieldErrors;
  return (
    (candidate.code === undefined || typeof candidate.code === "string") &&
    (candidate.message === undefined || typeof candidate.message === "string") &&
    (fieldErrors === undefined ||
      (typeof fieldErrors === "object" &&
        fieldErrors !== null &&
        !Array.isArray(fieldErrors) &&
        Object.values(fieldErrors).every((message) => typeof message === "string")))
  );
}

export const authApi = {
  register: (input: { email: string; name: string; password: string }) =>
    request<UserProfile>("/auth/register", {
      method: "POST",
      body: input,
    }),

  login: (input: { email: string; password: string }) =>
    request<AccessTokenResponse>("/auth/login", {
      method: "POST",
      body: input,
    }),

  me: (accessToken: string) =>
    request<UserProfile>("/auth/me", { accessToken }),
};
