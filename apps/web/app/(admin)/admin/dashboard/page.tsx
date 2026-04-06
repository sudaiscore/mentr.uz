'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { getAdminDashboard, type AdminDashboard } from '@/lib/api/admin';

function formatWhen(value: string) {
  return new Date(value).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

const statCards = [
  { key: 'totalTeachers', label: 'Teachers', accent: 'bg-rose-50 text-rose-700' },
  { key: 'totalStudents', label: 'Students', accent: 'bg-blue-50 text-blue-700' },
  { key: 'totalParents', label: 'Parents', accent: 'bg-emerald-50 text-emerald-700' },
  { key: 'totalGroups', label: 'Groups', accent: 'bg-amber-50 text-amber-700' },
] as const;

export default function AdminDashboardPage() {
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    getAdminDashboard()
      .then(setDashboard)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load dashboard.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return <div className="rounded-2xl border border-gray-100 bg-white p-10 text-sm text-gray-400 shadow-sm">Loading admin dashboard…</div>;
  }

  if (error || !dashboard) {
    return <div className="rounded-2xl border border-red-200 bg-red-50 p-6 text-sm text-red-700">{error || 'Dashboard unavailable.'}</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Admin dashboard</h1>
          <p className="text-sm text-gray-500">Platform overview and recent admin actions.</p>
        </div>
        <Link href="/admin/teachers" className="btn-primary text-sm">
          Manage teachers
        </Link>
      </div>

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        {statCards.map((card) => (
          <div key={card.key} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
            <div className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${card.accent}`}>
              {card.label}
            </div>
            <p className="mt-4 text-3xl font-bold text-gray-900">{dashboard[card.key]}</p>
          </div>
        ))}
      </div>

      <div className="grid gap-6 xl:grid-cols-[1.3fr_0.9fr]">
        <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between gap-3">
            <div>
              <h2 className="text-lg font-semibold text-gray-900">Recent admin actions</h2>
              <p className="text-sm text-gray-500">Create, suspend, and activate events appear here.</p>
            </div>
          </div>

          {dashboard.recentActions.length === 0 ? (
            <div className="rounded-xl border border-dashed border-gray-200 bg-gray-50 px-4 py-8 text-center text-sm text-gray-400">
              No admin actions yet.
            </div>
          ) : (
            <div className="space-y-3">
              {dashboard.recentActions.map((item) => (
                <div key={item.id} className="rounded-xl border border-gray-100 px-4 py-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <p className="text-sm font-semibold text-gray-900">{item.action.replaceAll('_', ' ')}</p>
                      <p className="text-sm text-gray-500">{item.description ?? 'Admin action recorded.'}</p>
                    </div>
                    <div className="text-right text-xs text-gray-400">
                      <p>{item.adminPhone}</p>
                      <p>{formatWhen(item.createdAt)}</p>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <h2 className="text-lg font-semibold text-gray-900">Teacher access snapshot</h2>
          <p className="mt-1 text-sm text-gray-500">Quick read on current tenant availability.</p>

          <div className="mt-5 space-y-4">
            <div className="rounded-xl bg-emerald-50 px-4 py-4">
              <p className="text-sm font-medium text-emerald-800">Active teachers</p>
              <p className="mt-2 text-2xl font-bold text-emerald-900">{dashboard.activeTeachers}</p>
            </div>
            <div className="rounded-xl bg-rose-50 px-4 py-4">
              <p className="text-sm font-medium text-rose-800">Suspended teachers</p>
              <p className="mt-2 text-2xl font-bold text-rose-900">{dashboard.suspendedTeachers}</p>
            </div>
          </div>
        </section>
      </div>
    </div>
  );
}
