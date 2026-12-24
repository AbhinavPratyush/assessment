export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  code?: string;
  errors?: Record<string, string>;
}

export class ApiError extends Error {
  status: number;
  code?: string;
  fieldErrors?: Record<string, string>;

  constructor(status: number, message: string, code?: string, fieldErrors?: Record<string, string>) {
    super(message);
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

const ACCESS_KEY = 'assessment_access_token';
const REFRESH_KEY = 'assessment_refresh_token';
const RENDER_STATIC_HOST = 'frontend-assessment-site.onrender.com';
const RENDER_BACKEND_URL = 'https://backend-assessment-wa52.onrender.com';

export function resolveApiBase(
  envBase = import.meta.env.VITE_API_BASE_URL,
  hostname = typeof window !== 'undefined' ? window.location?.hostname : undefined
): string {
  const configured = (envBase ?? '').trim().replace(/\/+$/, '');
  if (configured) {
    return configured;
  }
  if (hostname === RENDER_STATIC_HOST) {
    return RENDER_BACKEND_URL;
  }
  return '';
}

export function apiUrl(path: string): string {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  return `${resolveApiBase()}/api/v1${normalizedPath}`;
}

export function getAccessToken(): string | null {
  return localStorage.getItem(ACCESS_KEY);
}

export function getRefreshToken(): string | null {
  return localStorage.getItem(REFRESH_KEY);
}

export function setSessionTokens(accessToken: string, refreshToken: string): void {
  localStorage.setItem(ACCESS_KEY, accessToken);
  localStorage.setItem(REFRESH_KEY, refreshToken);
}

export function clearSessionTokens(): void {
  localStorage.removeItem(ACCESS_KEY);
  localStorage.removeItem(REFRESH_KEY);
}

async function parseError(res: Response): Promise<ApiError> {
  try {
    const data = (await res.json()) as ProblemDetail;
    const baseMsg = data.detail || data.title || 'Request failed';
    const fieldMsgs = data.errors ? Object.values(data.errors).filter(Boolean) : [];
    const message = fieldMsgs.length > 0 ? `${baseMsg} (${fieldMsgs.join('; ')})` : baseMsg;
    return new ApiError(res.status, message, data.code, data.errors);
  } catch {
    return new ApiError(res.status, res.statusText || 'Request failed');
  }
}

async function tryRefreshToken(): Promise<string | null> {
  const refresh = getRefreshToken();
  if (!refresh) return null;
  const res = await fetch(apiUrl('/auth/refresh'), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken: refresh }),
  });
  if (!res.ok) {
    clearSessionTokens();
    return null;
  }
  const data = await res.json();
  setSessionTokens(data.accessToken, data.refreshToken);
  return data.accessToken;
}

export async function apiFetch<T>(path: string, init: RequestInit = {}, auth = false): Promise<T> {
  const headers = new Headers(init.headers || {});
  if (!headers.has('Content-Type') && init.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (auth) {
    const token = getAccessToken();
    if (token) headers.set('Authorization', `Bearer ${token}`);
  }

  let res = await fetch(apiUrl(path), { ...init, headers });
  if (auth && res.status === 401) {
    const refreshed = await tryRefreshToken();
    if (refreshed) {
      headers.set('Authorization', `Bearer ${refreshed}`);
      res = await fetch(apiUrl(path), { ...init, headers });
    }
  }

  if (!res.ok) {
    throw await parseError(res);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return (await res.json()) as T;
}

