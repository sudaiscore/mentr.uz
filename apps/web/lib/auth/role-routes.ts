export type AppRole =
  | 'TEACHER'
  | 'PARENT'
  | 'STUDENT'
  | 'SUPER_ADMIN'
  | 'ADMIN';

function normalizeRole(role?: string | null): AppRole | null {
  if (!role) return null;
  const value = role.toUpperCase();

  if (value === 'ADMIN') return 'SUPER_ADMIN';
  if (
    value === 'TEACHER' ||
    value === 'PARENT' ||
    value === 'STUDENT' ||
    value === 'SUPER_ADMIN'
  ) {
    return value;
  }

  return null;
}

export function getDefaultRouteForRole(role?: string | null): string {
  const normalized = normalizeRole(role);

  switch (normalized) {
    case 'PARENT':
      return '/parent/dashboard';
    case 'STUDENT':
      return '/student/dashboard';
    case 'SUPER_ADMIN':
      return '/admin/dashboard';
    case 'TEACHER':
    default:
      return '/app/dashboard';
  }
}

export function isRoleAllowedForPath(role: string | null | undefined, pathname: string): boolean {
  const normalized = normalizeRole(role);
  if (!normalized) return false;

  if (pathname.startsWith('/app')) return normalized === 'TEACHER';
  if (pathname.startsWith('/parent')) return normalized === 'PARENT';
  if (pathname.startsWith('/student')) return normalized === 'STUDENT';
  if (pathname.startsWith('/admin')) return normalized === 'SUPER_ADMIN';

  return true;
}
