'use client';

/**
 * Auth context — lightweight React Context wrapping the token + user state.
 *
 * Lifecycle:
 * 1. On mount: restore session from localStorage (synchronous read).
 * 2. If tokens exist: call /auth/me to revalidate and refresh the profile.
 * 3. login() / register(): call backend, store tokens, push to redirectTo.
 * 4. logout(): call backend (best-effort), clear storage, push to /login.
 *
 * This lives at the root layout so every subtree has access.
 */

import React, {
  createContext,
  useCallback,
  useEffect,
  useState,
} from 'react';
import { useRouter } from 'next/navigation';
import { authStorage } from './auth-storage';
import {
  apiLogin,
  apiLogout,
  apiMe,
  apiRegister,
  type MeData,
} from './auth-client';
import { getDefaultRouteForRole } from './role-routes';

// ─── Types ────────────────────────────────────────────────────────────────────

export interface AuthContextValue {
  /** The current user profile, or null if not authenticated. */
  user: MeData | null;
  /** True while session is being bootstrapped from localStorage. */
  loading: boolean;
  /** True if the session is fully confirmed (user ≠ null). */
  isAuthenticated: boolean;
  login: (phone: string, password: string) => Promise<void>;
  register: (fullName: string, phone: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

// ─── Provider ─────────────────────────────────────────────────────────────────

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const [user, setUser] = useState<MeData | null>(null);
  const [loading, setLoading] = useState(true); // starts true: bootstrapping

  // ── Bootstrap: restore session on mount ───────────────────────────────────
  useEffect(() => {
    async function bootstrap() {
      if (!authStorage.hasSession()) {
        setLoading(false);
        return;
      }

      authStorage.syncSessionCookies();

      try {
        const me = await apiMe();
        setUser(me);
      } catch {
        // Token invalid / expired and refresh also failed inside apiRequest
        authStorage.clearSession();
        setUser(null);
      } finally {
        setLoading(false);
      }
    }
    bootstrap();
  }, []);

  // ── Login ─────────────────────────────────────────────────────────────────
  const login = useCallback(async (phone: string, password: string) => {
    const data = await apiLogin(phone, password);
    authStorage.setSession(data.accessToken, data.refreshToken, data.user);
    // Fetch full profile (includes profileId / fullName)
    const me = await apiMe();
    setUser(me);
    router.push(data.redirectTo ?? getDefaultRouteForRole(me.role ?? data.user.role));
  }, [router]);

  // ── Register ──────────────────────────────────────────────────────────────
  const register = useCallback(
    async (fullName: string, phone: string, password: string) => {
      const data = await apiRegister(fullName, phone, password);
      authStorage.setSession(data.accessToken, data.refreshToken, data.user);
      const me = await apiMe();
      setUser(me);
      router.push(data.redirectTo ?? getDefaultRouteForRole(me.role ?? data.user.role));
    },
    [router],
  );

  // ── Logout ────────────────────────────────────────────────────────────────
  const logout = useCallback(async () => {
    const refreshToken = authStorage.getRefreshToken();
    if (refreshToken) {
      try {
        await apiLogout(refreshToken);
      } catch {
        // Best-effort: always clear locally even if backend fails
      }
    }
    authStorage.clearSession();
    setUser(null);
    router.push('/login');
  }, [router]);

  const value: AuthContextValue = {
    user,
    loading,
    isAuthenticated: !!user,
    login,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
