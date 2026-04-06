'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { RouteGuard } from '@/lib/auth/route-guard';
import { useAuth } from '@/lib/auth/use-auth';
import { getStudentDisplayName } from '@/lib/student/student-utils';

const NAV_ITEMS = [
  { href: '/student/dashboard', label: 'Dashboard' },
  { href: '/student/homework', label: 'Homework' },
  { href: '/student/tests', label: 'Tests' },
  { href: '/student/payments', label: 'Payments' },
  { href: '/student/ranking', label: 'Ranking' },
  { href: '/student/messages', label: 'Messages' },
  { href: '/student/notifications', label: 'Notifications' },
];

function StudentSidebar() {
  const pathname = usePathname();
  const { user, logout } = useAuth();

  const fullName = getStudentDisplayName(user);
  const initials = fullName
    .split(' ')
    .map((part) => part[0])
    .slice(0, 2)
    .join('')
    .toUpperCase();

  return (
    <aside className="hidden w-64 shrink-0 border-r border-amber-100 bg-white md:flex md:flex-col">
      <div className="flex h-16 items-center border-b border-amber-100 px-5">
        <Link href="/student/dashboard" className="flex items-center gap-2">
          <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-amber-500 text-xs font-bold text-white">
            S
          </span>
          <div>
            <p className="text-sm font-semibold text-gray-900">
              mentr<span className="text-amber-500">.uz</span>
            </p>
            <p className="text-[11px] uppercase tracking-[0.2em] text-amber-500">
              Student App
            </p>
          </div>
        </Link>
      </div>

      <nav className="flex-1 px-3 py-4">
        <ul className="space-y-1">
          {NAV_ITEMS.map((item) => {
            const active = pathname === item.href || pathname.startsWith(item.href + '/');

            return (
              <li key={item.href}>
                <Link
                  href={item.href}
                  className={`flex items-center justify-between rounded-xl px-3 py-2.5 text-sm transition-colors ${
                    active
                      ? 'bg-amber-50 font-medium text-amber-700'
                      : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
                  }`}
                >
                  <span>{item.label}</span>
                  {active ? <span className="h-1.5 w-1.5 rounded-full bg-amber-500" /> : null}
                </Link>
              </li>
            );
          })}
        </ul>
      </nav>

      <div className="border-t border-amber-100 p-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-amber-100 text-sm font-semibold text-amber-700">
            {initials}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium text-gray-900">{fullName}</p>
            <p className="truncate text-xs text-gray-400">{user?.phone}</p>
          </div>
          <button
            onClick={logout}
            className="rounded-lg p-2 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-700"
            title="Sign out"
          >
            Logout
          </button>
        </div>
      </div>
    </aside>
  );
}

function StudentMobileNav() {
  const pathname = usePathname();

  return (
    <div className="border-b border-amber-100 bg-white px-4 pb-4 md:hidden">
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
        {NAV_ITEMS.map((item) => {
          const active = pathname === item.href || pathname.startsWith(item.href + '/');

          return (
            <Link
              key={item.href}
              href={item.href}
              className={`rounded-xl px-3 py-2 text-center text-sm font-medium transition-colors ${
                active
                  ? 'bg-amber-500 text-white'
                  : 'bg-gray-50 text-gray-600 hover:bg-gray-100'
              }`}
            >
              {item.label}
            </Link>
          );
        })}
      </div>
    </div>
  );
}

export default function StudentLayout({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();

  return (
    <RouteGuard requiredRole="STUDENT">
      <div className="flex min-h-screen bg-gradient-to-b from-amber-50/70 to-white">
        <StudentSidebar />

        <div className="flex min-h-screen flex-1 flex-col">
          <header className="border-b border-amber-100 bg-white/90 px-4 py-4 backdrop-blur md:px-6">
            <div className="flex items-center justify-between gap-3">
              <div>
                <p className="text-xs font-semibold uppercase tracking-[0.24em] text-amber-600">
                  Student Portal
                </p>
                <h1 className="text-lg font-semibold text-gray-900 md:text-xl">
                  Welcome back
                  {user?.profile?.fullName ? `, ${user.profile.fullName}` : ''}
                </h1>
              </div>
              <button
                onClick={logout}
                className="rounded-xl border border-gray-200 px-3 py-2 text-sm font-medium text-gray-600 transition-colors hover:border-amber-200 hover:text-amber-700 md:hidden"
              >
                Logout
              </button>
            </div>
          </header>

          <StudentMobileNav />

          <main className="flex-1 px-4 py-6 md:px-6">{children}</main>
        </div>
      </div>
    </RouteGuard>
  );
}



