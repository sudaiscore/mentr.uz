'use client';

/**
 * RouteGuard: wraps a subtree and redirects unauthenticated/wrong-role users.
 *
 * Usage:
 *   <RouteGuard requiredRole="TEACHER">...</RouteGuard>
 *
 * Behavior:
 * - While loading (session bootstrapping): shows centered spinner.
 * - If not authenticated: redirect to /login.
 * - If wrong role: redirect to /login (cross-role access denied).
 * - If OK: renders children.
 */

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth/use-auth';
import { getDefaultRouteForRole } from '@/lib/auth/role-routes';

interface RouteGuardProps {
  /** If provided, user's role must match (case-insensitive). */
  requiredRole?: string;
  children: React.ReactNode;
}

export function RouteGuard({ requiredRole, children }: RouteGuardProps) {
  const { user, loading, isAuthenticated } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (loading) return; // still bootstrapping

    if (!isAuthenticated) {
      router.replace('/login');
      return;
    }

    if (requiredRole && user?.role?.toUpperCase() !== requiredRole.toUpperCase()) {
      router.replace(getDefaultRouteForRole(user?.role));
    }
  }, [loading, isAuthenticated, user, requiredRole, router]);

  // Spinner while bootstrapping or about to redirect
  if (loading || !isAuthenticated) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-gray-50">
        <div className="h-8 w-8 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
      </div>
    );
  }

  if (requiredRole && user?.role?.toUpperCase() !== requiredRole.toUpperCase()) {
    // Render nothing while redirect is happening
    return null;
  }

  return <>{children}</>;
}
