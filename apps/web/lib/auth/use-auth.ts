'use client';

import { useContext } from 'react';
import { AuthContext, type AuthContextValue } from './auth-context';

/**
 * Access auth state and actions from any client component.
 *
 * @example
 * const { user, loading, login, logout } = useAuth();
 */
export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside <AuthProvider>');
  }
  return ctx;
}
