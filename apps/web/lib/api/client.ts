/**
 * Thin fetch wrapper.
 *
 * Features:
 * - Prepends NEXT_PUBLIC_API_URL to all paths.
 * - Injects Authorization: Bearer <accessToken> from storage.
 * - Attempts one silent token refresh on 401, then retries the request.
 * - Throws a plain ApiError with the backend's message on non-2xx.
 *
 * This is intentionally lightweight — no Axios, no SWR dependency here.
 */

import { config } from '../config';
import { authStorage } from '../auth/auth-storage';

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
    public readonly data?: unknown,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

type RequestOptions = Omit<RequestInit, 'body'> & {
  body?: unknown;
  /** Skip auth header injection (used for login/register/refresh). */
  skipAuth?: boolean;
};

async function parseResponse<T>(res: Response): Promise<T> {
  const ct = res.headers.get('content-type') ?? '';
  const isJson = ct.includes('application/json');
  const body = isJson ? await res.json() : await res.text();

  if (!res.ok) {
    // Backend sends { success: false, message: "..." }
    const message =
      (typeof body === 'object' && body !== null && 'message' in body
        ? (body as { message?: string }).message
        : undefined) ?? res.statusText;
    throw new ApiError(res.status, message, body);
  }

  // Backend wraps success in { success: true, data: ... }
  if (isJson && typeof body === 'object' && body !== null && 'data' in body) {
    return (body as { data: T }).data;
  }
  return body as T;
}

/** Internal: attempt a silent refresh and store new tokens. */
async function silentRefresh(): Promise<boolean> {
  const refreshToken = authStorage.getRefreshToken();
  if (!refreshToken) return false;

  try {
    const res = await fetch(`${config.apiUrl}/api/v1/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken }),
    });

    if (!res.ok) {
      authStorage.clearSession();
      return false;
    }

    const json = await res.json() as { data: { accessToken: string; refreshToken: string; user: { id: string; phone: string; role: string } } };
    authStorage.setSession(json.data.accessToken, json.data.refreshToken, json.data.user);
    return true;
  } catch {
    authStorage.clearSession();
    return false;
  }
}

export async function apiRequest<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const { body, skipAuth = false, ...fetchOptions } = options;

  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(fetchOptions.headers as Record<string, string>),
  };

  if (!skipAuth) {
    const token = authStorage.getAccessToken();
    if (token) headers['Authorization'] = `Bearer ${token}`;
  }

  const init: RequestInit = {
    ...fetchOptions,
    headers,
    ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
  };

  let res = await fetch(`${config.apiUrl}${path}`, init);

  // One silent refresh on 401
  if (res.status === 401 && !skipAuth) {
    const refreshed = await silentRefresh();
    if (refreshed) {
      const newToken = authStorage.getAccessToken();
      if (newToken) headers['Authorization'] = `Bearer ${newToken}`;
      res = await fetch(`${config.apiUrl}${path}`, { ...init, headers });
    }
  }

  return parseResponse<T>(res);
}
