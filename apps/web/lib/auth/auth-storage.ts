/**
 * Token persistence using localStorage.
 *
 * Strategy: localStorage with SSR guards.
 * - Simple, zero-dependency, survives page refresh.
 * - Not HttpOnly (trade-off accepted for MVP; a future hardening pass
 *   can switch to an HttpOnly cookie relay via a Next.js Route Handler).
 * - Every read is guarded with typeof window !== 'undefined' so it
 *   never crashes during Next.js SSR/RSC rendering.
 */

const KEYS = {
  accessToken: 'mentr_access_token',
  refreshToken: 'mentr_refresh_token',
  user: 'mentr_user',
} as const;

const COOKIE_KEYS = {
  session: 'mentr_session',
  userRole: 'mentr_user_role',
} as const;

const SESSION_COOKIE_MAX_AGE = 60 * 60 * 24 * 7; // 7 days

export interface StoredUser {
  id: string;
  phone: string;
  role: string;
}

function isBrowser() {
  return typeof window !== 'undefined';
}

function writeCookie(name: string, value: string, maxAge: number) {
  if (!isBrowser()) return;
  document.cookie =
    `${name}=${encodeURIComponent(value)}; Path=/; Max-Age=${maxAge}; SameSite=Lax`;
}

function clearCookie(name: string) {
  if (!isBrowser()) return;
  document.cookie = `${name}=; Path=/; Max-Age=0; SameSite=Lax`;
}

export const authStorage = {
  getAccessToken(): string | null {
    if (!isBrowser()) return null;
    return localStorage.getItem(KEYS.accessToken);
  },

  getRefreshToken(): string | null {
    if (!isBrowser()) return null;
    return localStorage.getItem(KEYS.refreshToken);
  },

  getUser(): StoredUser | null {
    if (!isBrowser()) return null;
    try {
      const raw = localStorage.getItem(KEYS.user);
      return raw ? (JSON.parse(raw) as StoredUser) : null;
    } catch {
      return null;
    }
  },

  getRole(): string | null {
    return this.getUser()?.role ?? null;
  },

  setSession(accessToken: string, refreshToken: string, user: StoredUser): void {
    if (!isBrowser()) return;
    localStorage.setItem(KEYS.accessToken, accessToken);
    localStorage.setItem(KEYS.refreshToken, refreshToken);
    localStorage.setItem(KEYS.user, JSON.stringify(user));
    writeCookie(COOKIE_KEYS.session, '1', SESSION_COOKIE_MAX_AGE);
    writeCookie(COOKIE_KEYS.userRole, user.role, SESSION_COOKIE_MAX_AGE);
  },

  clearSession(): void {
    if (!isBrowser()) return;
    localStorage.removeItem(KEYS.accessToken);
    localStorage.removeItem(KEYS.refreshToken);
    localStorage.removeItem(KEYS.user);
    clearCookie(COOKIE_KEYS.session);
    clearCookie(COOKIE_KEYS.userRole);
  },

  hasSession(): boolean {
    return !!this.getAccessToken();
  },

  syncSessionCookies(): void {
    if (!isBrowser()) return;

    const accessToken = this.getAccessToken();
    const user = this.getUser();

    if (!accessToken || !user) {
      clearCookie(COOKIE_KEYS.session);
      clearCookie(COOKIE_KEYS.userRole);
      return;
    }

    writeCookie(COOKIE_KEYS.session, '1', SESSION_COOKIE_MAX_AGE);
    writeCookie(COOKIE_KEYS.userRole, user.role, SESSION_COOKIE_MAX_AGE);
  },
};
