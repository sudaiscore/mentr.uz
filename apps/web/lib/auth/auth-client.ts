/** Typed wrappers for every auth-related backend endpoint. */

import { apiRequest } from '../api/client';

// ─── Shared response shape ────────────────────────────────────────────────────

export interface AuthUser {
  id: string;
  phone: string;
  role: string;
}

export interface LoginData {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: AuthUser;
  redirectTo: string;
}

export interface MeData {
  id: string;
  phone: string;
  role: string;
  active: boolean;
  profile: {
    profileId: string;
    fullName: string;
  } | null;
}

// ─── Calls ────────────────────────────────────────────────────────────────────

export function apiLogin(phone: string, password: string): Promise<LoginData> {
  return apiRequest<LoginData>('/api/v1/auth/login', {
    method: 'POST',
    body: { phone, password },
    skipAuth: true,
  });
}

export function apiRegister(
  fullName: string,
  phone: string,
  password: string,
): Promise<LoginData> {
  return apiRequest<LoginData>('/api/v1/auth/register', {
    method: 'POST',
    body: { fullName, phone, password },
    skipAuth: true,
  });
}

export function apiLogout(refreshToken: string): Promise<void> {
  return apiRequest<void>('/api/v1/auth/logout', {
    method: 'POST',
    body: { refreshToken },
  });
}

export function apiMe(): Promise<MeData> {
  return apiRequest<MeData>('/api/v1/auth/me');
}
