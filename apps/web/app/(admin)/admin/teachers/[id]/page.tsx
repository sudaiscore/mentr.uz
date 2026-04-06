'use client';

import Link from 'next/link';
import { useParams } from 'next/navigation';
import { useEffect, useMemo, useState } from 'react';
import { activateAdminTeacher, getAdminTeacher, suspendAdminTeacher, type AdminTeacherDetail } from '@/lib/api/admin';
import { ApiError } from '@/lib/api/client';

function formatWhen(value: string) {
  return new Date(value).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export default function AdminTeacherDetailPage() {
  const params = useParams<{ id: string }>();
  const teacherId = useMemo(() => {
    const raw = params?.id;
    return Array.isArray(raw) ? raw[0] : raw;
  }, [params]);

  const [teacher, setTeacher] = useState<AdminTeacherDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!teacherId) return;

    setLoading(true);
    setError('');
    getAdminTeacher(teacherId)
      .then(setTeacher)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load teacher details.'))
      .finally(() => setLoading(false));
  }, [teacherId]);

  async function handleStatusChange(nextAction: 'activate' | 'suspend') {
    if (!teacherId) return;
    setSaving(true);
    setError('');
    try {
      const updated = nextAction === 'activate'
        ? await activateAdminTeacher(teacherId)
        : await suspendAdminTeacher(teacherId);
      setTeacher(updated);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to update teacher status.');
    } finally {
      setSaving(false);
    }
  }

  if (loading) {
    return <div className="rounded-2xl border border-gray-100 bg-white p-10 text-sm text-gray-400 shadow-sm">Loading teacher details…</div>;
  }

  if (error || !teacher) {
    return (
      <div className="space-y-4">
        <Link href="/admin/teachers" className="text-sm text-gray-500 hover:text-gray-900">← Back to teachers</Link>
        <div className="rounded-2xl border border-red-200 bg-red-50 p-6 text-sm text-red-700">{error || 'Teacher not found.'}</div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <Link href="/admin/teachers" className="text-sm text-gray-500 transition-colors hover:text-gray-900">
            ← Back to teachers
          </Link>
          <h1 className="mt-2 text-2xl font-bold text-gray-900">{teacher.fullName}</h1>
          <p className="text-sm text-gray-500">{teacher.brandName ?? 'No brand name set'} · {teacher.phone}</p>
        </div>
        <div className="flex gap-2">
          {teacher.active ? (
            <button
              onClick={() => handleStatusChange('suspend')}
              disabled={saving}
              className="rounded-xl bg-rose-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-rose-700 disabled:opacity-60"
            >
              {saving ? 'Updating…' : 'Suspend teacher'}
            </button>
          ) : (
            <button
              onClick={() => handleStatusChange('activate')}
              disabled={saving}
              className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-emerald-700 disabled:opacity-60"
            >
              {saving ? 'Updating…' : 'Activate teacher'}
            </button>
          )}
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>
      )}

      <div className="grid gap-4 lg:grid-cols-3">
        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Status</p>
          <div className="mt-3 flex items-center gap-3">
            <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
              teacher.active ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'
            }`}>
              {teacher.status}
            </span>
            <span className="text-sm text-gray-500">{teacher.accessSummary}</span>
          </div>
        </div>

        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Students</p>
          <p className="mt-3 text-3xl font-bold text-gray-900">{teacher.studentsCount}</p>
        </div>

        <div className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Groups</p>
          <p className="mt-3 text-3xl font-bold text-gray-900">{teacher.groupsCount}</p>
        </div>
      </div>

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <h2 className="text-lg font-semibold text-gray-900">Teacher profile</h2>
        <div className="mt-4 grid gap-4 md:grid-cols-2">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Phone</p>
            <p className="mt-1 text-sm text-gray-800">{teacher.phone}</p>
          </div>
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Brand name</p>
            <p className="mt-1 text-sm text-gray-800">{teacher.brandName ?? 'Not set'}</p>
          </div>
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Created</p>
            <p className="mt-1 text-sm text-gray-800">{formatWhen(teacher.createdAt)}</p>
          </div>
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Last updated</p>
            <p className="mt-1 text-sm text-gray-800">{formatWhen(teacher.updatedAt)}</p>
          </div>
        </div>
      </section>

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <h2 className="text-lg font-semibold text-gray-900">Recent admin actions</h2>
        <p className="mt-1 text-sm text-gray-500">Basic audit visibility for this teacher account.</p>

        {teacher.recentAuditActions.length === 0 ? (
          <div className="mt-4 rounded-xl border border-dashed border-gray-200 bg-gray-50 px-4 py-8 text-center text-sm text-gray-400">
            No admin actions recorded for this teacher yet.
          </div>
        ) : (
          <div className="mt-4 space-y-3">
            {teacher.recentAuditActions.map((action) => (
              <div key={action.id} className="rounded-xl border border-gray-100 px-4 py-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <p className="text-sm font-semibold text-gray-900">{action.action.replaceAll('_', ' ')}</p>
                    <p className="text-sm text-gray-500">{action.description ?? 'Admin action recorded.'}</p>
                  </div>
                  <div className="text-right text-xs text-gray-400">
                    <p>{action.adminPhone}</p>
                    <p>{formatWhen(action.createdAt)}</p>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
