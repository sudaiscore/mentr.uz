'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { RouteGuard } from '@/lib/auth/route-guard';
import { useAuth } from '@/lib/auth/use-auth';

const coreNavItems = [
  { href: '/app/dashboard', label: 'Dashboard', icon: '🏠' },
  { href: '/app/students', label: 'Students', icon: '👥' },
  { href: '/app/groups', label: 'Groups', icon: '🏫' },
  { href: '/app/schedule', label: 'Schedule', icon: '📅' },
  { href: '/app/attendance', label: 'Attendance', icon: '✅' },
  { href: '/app/homework', label: 'Homework', icon: '📝' },
  { href: '/app/tests', label: 'Tests', icon: '🧪' },
  { href: '/app/payments', label: 'Payments', icon: '💳' },
  { href: '/app/messages', label: 'Messages', icon: '💬' },
  { href: '/app/notifications', label: 'Notifications', icon: '🔔' },
];

const soonNavItems = [
  { href: '/app/analytics', label: 'Analytics', icon: '📊' },
];

const settingsItems = [
  { href: '/app/settings/profile', label: 'Profile' },
  { href: '/app/settings/notifications', label: 'Notifications' },
  { href: '/app/settings/language', label: 'Language' },
];

function TeacherSidebar() {
  const pathname = usePathname();
  const { user, logout } = useAuth();

  const fullName = user?.profile?.fullName ?? user?.phone ?? 'Teacher';
  const initials = fullName
    .split(' ')
    .map((w) => w[0])
    .slice(0, 2)
    .join('')
    .toUpperCase();

  function isActive(href: string) {
    return pathname === href || pathname.startsWith(href + '/');
  }

  return (
    <aside className="hidden w-60 shrink-0 flex-col border-r border-gray-100 bg-white md:flex">
      <div className="flex h-16 items-center border-b border-gray-100 px-5">
        <Link href="/app/dashboard" className="flex items-center gap-2">
          <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-600 text-xs font-bold text-white">
            M
          </span>
          <span className="text-sm font-semibold text-gray-900">
            mentr<span className="text-indigo-600">.uz</span>
          </span>
        </Link>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4">
        <ul className="space-y-0.5">
          {coreNavItems.map((item) => (
            <li key={item.href}>
              <Link
                href={item.href}
                className={`flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition-colors ${
                  isActive(item.href)
                    ? 'bg-indigo-50 font-medium text-indigo-700'
                    : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
                }`}
              >
                <span className="text-base">{item.icon}</span>
                {item.label}
                {isActive(item.href) && <span className="ml-auto h-1.5 w-1.5 rounded-full bg-indigo-500" />}
              </Link>
            </li>
          ))}
        </ul>

        <div className="mt-4">
          <p className="mb-1 px-3 text-xs font-semibold uppercase tracking-wide text-gray-300">
            Coming soon
          </p>
          <ul className="space-y-0.5">
            {soonNavItems.map((item) => (
              <li key={item.href}>
                <span className="flex cursor-not-allowed items-center gap-3 rounded-lg px-3 py-2 text-sm text-gray-500 opacity-40">
                  <span className="text-base">{item.icon}</span>
                  {item.label}
                  <span className="ml-auto text-xs text-gray-300">🔒</span>
                </span>
              </li>
            ))}
          </ul>
        </div>

        <div className="mt-6">
          <p className="mb-1 px-3 text-xs font-semibold uppercase tracking-wide text-gray-400">
            Settings
          </p>
          <ul className="space-y-0.5">
            {settingsItems.map((item) => (
              <li key={item.href}>
                <Link
                  href={item.href}
                  className={`flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition-colors ${
                    isActive(item.href)
                      ? 'bg-indigo-50 font-medium text-indigo-700'
                      : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
                  }`}
                >
                  ⚙️ {item.label}
                </Link>
              </li>
            ))}
          </ul>
        </div>
      </nav>

      <div className="border-t border-gray-100 p-4">
        <div className="flex items-center gap-3">
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-sm font-semibold text-indigo-600">
            {initials}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium text-gray-900">{fullName}</p>
            <p className="truncate text-xs text-gray-400">{user?.phone}</p>
          </div>
          <button
            onClick={logout}
            title="Sign out"
            className="shrink-0 rounded p-1 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-700"
          >
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-4 w-4">
              <path
                fillRule="evenodd"
                d="M3 4.25A2.25 2.25 0 015.25 2h5.5A2.25 2.25 0 0113 4.25v2a.75.75 0 01-1.5 0v-2a.75.75 0 00-.75-.75h-5.5a.75.75 0 00-.75.75v11.5c0 .414.336.75.75.75h5.5a.75.75 0 00.75-.75v-2a.75.75 0 011.5 0v2A2.25 2.25 0 0110.75 18h-5.5A2.25 2.25 0 013 15.75V4.25z"
                clipRule="evenodd"
              />
              <path
                fillRule="evenodd"
                d="M6 10a.75.75 0 01.75-.75h9.546l-1.048-.943a.75.75 0 111.004-1.114l2.5 2.25a.75.75 0 010 1.114l-2.5 2.25a.75.75 0 11-1.004-1.114l1.048-.943H6.75A.75.75 0 016 10z"
                clipRule="evenodd"
              />
            </svg>
          </button>
        </div>
      </div>
    </aside>
  );
}

export default function TeacherLayout({ children }: { children: React.ReactNode }) {
  return (
    <RouteGuard requiredRole="TEACHER">
      <div className="flex min-h-screen bg-gray-50">
        <TeacherSidebar />

        <div className="flex flex-1 flex-col">
          <header className="flex h-16 items-center border-b border-gray-100 bg-white px-6">
            <div className="ml-auto flex items-center gap-3">
              <Link
                href="/app/notifications"
                className="text-sm text-gray-500 transition-colors hover:text-gray-900"
                title="Notifications"
              >
                🔔
              </Link>
            </div>
          </header>

          <main className="flex-1 overflow-y-auto p-6">{children}</main>
        </div>
      </div>
    </RouteGuard>
  );
}
