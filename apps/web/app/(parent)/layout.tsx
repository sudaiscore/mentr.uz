'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { RouteGuard } from '@/lib/auth/route-guard';
import { useAuth } from '@/lib/auth/use-auth';

const NAV_ITEMS = [
  { href: '/parent/dashboard', label: 'Dashboard' },
  { href: '/parent/children', label: 'Children' },
  { href: '/parent/payments', label: 'Payments' },
  { href: '/parent/messages', label: 'Messages' },
  { href: '/parent/notifications', label: 'Notifications' },
];

function ParentSidebar() {
  const pathname = usePathname();
  const { user, logout } = useAuth();

  const fullName = user?.profile?.fullName ?? user?.phone ?? 'Parent';
  const initials = fullName
    .split(' ')
    .map((part) => part[0])
    .slice(0, 2)
    .join('')
    .toUpperCase();

  return (
    <aside className="hidden w-64 shrink-0 border-r border-emerald-100 bg-white md:flex md:flex-col">
      <div className="flex h-16 items-center border-b border-emerald-100 px-5">
        <Link href="/parent/dashboard" className="flex items-center gap-2">
          <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-600 text-xs font-bold text-white">
            P
          </span>
          <div>
            <p className="text-sm font-semibold text-gray-900">
              mentr<span className="text-emerald-600">.uz</span>
            </p>
            <p className="text-[11px] uppercase tracking-[0.2em] text-emerald-600">
              Parent App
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
                      ? 'bg-emerald-50 font-medium text-emerald-700'
                      : 'text-gray-600 hover:bg-gray-50 hover:text-gray-900'
                  }`}
                >
                  <span>{item.label}</span>
                  {active ? <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" /> : null}
                </Link>
              </li>
            );
          })}
        </ul>
      </nav>

      <div className="border-t border-emerald-100 p-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-emerald-100 text-sm font-semibold text-emerald-700">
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
            ↗
          </button>
        </div>
      </div>
    </aside>
  );
}

function ParentMobileNav() {
  const pathname = usePathname();

  return (
    <div className="border-b border-emerald-100 bg-white px-4 pb-4 md:hidden">
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        {NAV_ITEMS.map((item) => {
          const active = pathname === item.href || pathname.startsWith(item.href + '/');
          return (
            <Link
              key={item.href}
              href={item.href}
              className={`rounded-xl px-3 py-2 text-center text-sm font-medium transition-colors ${
                active
                  ? 'bg-emerald-600 text-white'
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

export default function ParentLayout({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();

  return (
    <RouteGuard requiredRole="PARENT">
      <div className="flex min-h-screen bg-gradient-to-b from-emerald-50/60 to-white">
        <ParentSidebar />

        <div className="flex min-h-screen flex-1 flex-col">
          <header className="border-b border-emerald-100 bg-white/90 px-4 py-4 backdrop-blur md:px-6">
            <div className="flex items-center justify-between gap-3">
              <div>
                <p className="text-xs font-semibold uppercase tracking-[0.24em] text-emerald-600">
                  Parent Portal
                </p>
                <h1 className="text-lg font-semibold text-gray-900 md:text-xl">
                  Welcome back{user?.profile?.fullName ? `, ${user.profile.fullName}` : ''}
                </h1>
              </div>
              <button
                onClick={logout}
                className="rounded-xl border border-gray-200 px-3 py-2 text-sm font-medium text-gray-600 transition-colors hover:border-emerald-200 hover:text-emerald-700 md:hidden"
              >
                Logout
              </button>
            </div>
          </header>

          <ParentMobileNav />

          <main className="flex-1 px-4 py-6 md:px-6">{children}</main>
        </div>
      </div>
    </RouteGuard>
  );
}



