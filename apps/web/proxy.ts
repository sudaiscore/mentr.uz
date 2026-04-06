import { type NextRequest, NextResponse } from 'next/server';
import {
  getDefaultRouteForRole,
  isRoleAllowedForPath,
} from './lib/auth/role-routes';

// Routes that require an authenticated session
const PROTECTED_PREFIXES = ['/app', '/parent', '/student', '/admin'];

// Routes accessible only to unauthenticated users (redirect if logged in)
const AUTH_ROUTES = ['/login', '/signup'];

export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;

  const hasSession = request.cookies.get('mentr_session')?.value === '1';
  const role = request.cookies.get('mentr_user_role')?.value ?? null;

  const isProtected = PROTECTED_PREFIXES.some((prefix) => pathname.startsWith(prefix));
  const isAuthRoute = AUTH_ROUTES.some((r) => pathname === r);

  if (isProtected && !hasSession) {
    const loginUrl = new URL('/login', request.url);
    loginUrl.searchParams.set('redirect', pathname);
    return NextResponse.redirect(loginUrl);
  }

  if (isProtected && role && !isRoleAllowedForPath(role, pathname)) {
    return NextResponse.redirect(new URL(getDefaultRouteForRole(role), request.url));
  }

  if (isAuthRoute && hasSession && role) {
    return NextResponse.redirect(new URL(getDefaultRouteForRole(role), request.url));
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    /*
     * Match all request paths EXCEPT:
     * - _next/static   (static files)
     * - _next/image    (image optimization)
     * - favicon.ico
     * - public files   (images, etc.)
     */
    '/((?!_next/static|_next/image|favicon.ico|.*\\.(?:svg|png|jpg|jpeg|gif|webp)$).*)',
  ],
};
