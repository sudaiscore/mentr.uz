'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import {
  getGroup,
  addStudentToGroup,
  removeStudentFromGroup,
  type GroupDetail,
  type GroupStudentItem,
  type PaymentDueType,
} from '@/lib/api/groups';
import { listStudents, type StudentListItem } from '@/lib/api/students';
import { getGroupAttendanceSummary, type GroupAttendanceSummary } from '@/lib/api/attendance';
import { getLessonsForGroup, type LessonPageItem } from '@/lib/api/lessons';
import { apiRequest } from '@/lib/api/client';
import { ApiError } from '@/lib/api/client';

// ─── Helpers ─────────────────────────────────────────────────────────────────

const WEEKDAY = ['', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];
const PAYMENT_DUE_LABELS: Record<PaymentDueType, string> = {
  BEGINNING_OF_MONTH: 'Start of month',
  END_OF_MONTH:       'End of month',
  PER_LESSON:         'Per lesson',
};
const LESSON_STATUS_COLORS: Record<string, string> = {
  SCHEDULED:   'bg-blue-50 text-blue-700',
  COMPLETED:   'bg-green-50 text-green-700',
  CANCELLED:   'bg-red-50 text-red-600',
  RESCHEDULED: 'bg-yellow-50 text-yellow-700',
};

function fmtInstant(s: string) {
  return new Date(s).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}
function fmtDate(s: string) {
  return new Date(s + 'T00:00:00').toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}
function fmtTime(iso: string) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

// ─── Section wrapper ──────────────────────────────────────────────────────────

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="rounded-xl border border-gray-100 bg-white p-6 shadow-sm">
      <h2 className="mb-4 text-sm font-semibold text-gray-700">{title}</h2>
      {children}
    </div>
  );
}

// ─── Students panel ───────────────────────────────────────────────────────────

function StudentsPanel({ group, onRefresh }: { group: GroupDetail; onRefresh: () => void }) {
  const [allStudents,  setAllStudents]  = useState<StudentListItem[]>([]);
  const [selectedId,   setSelectedId]   = useState('');
  const [customFee,    setCustomFee]    = useState('');
  const [adding,       setAdding]       = useState(false);
  const [addError,     setAddError]     = useState('');
  const [removingId,   setRemovingId]   = useState<string | null>(null);

  // Active student IDs already in group (to exclude from select)
  const currentIds = new Set(group.activeStudents.map((s) => s.studentId));

  useEffect(() => {
    listStudents({ status: 'ACTIVE', size: 200 })
      .then((r) => setAllStudents(r.content))
      .catch(() => {});
  }, []);

  const eligible = allStudents.filter((s) => !currentIds.has(s.id));

  async function handleAdd(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedId) { setAddError('Select a student.'); return; }
    setAdding(true); setAddError('');
    try {
      await addStudentToGroup(group.id, selectedId, customFee ? parseFloat(customFee) : undefined);
      setSelectedId(''); setCustomFee('');
      onRefresh();
    } catch (err) {
      setAddError(err instanceof ApiError ? err.message : 'Failed to add student.');
    } finally {
      setAdding(false);
    }
  }

  async function handleRemove(studentId: string) {
    if (!confirm('Remove this student from the group?')) return;
    setRemovingId(studentId);
    try {
      await removeStudentFromGroup(group.id, studentId);
      onRefresh();
    } catch (err) {
      alert(err instanceof ApiError ? err.message : 'Failed to remove.');
    } finally {
      setRemovingId(null);
    }
  }

  return (
    <div className="space-y-4">
      {/* Current students */}
      {group.activeStudents.length === 0 ? (
        <p className="text-sm text-gray-400">No active students in this group yet.</p>
      ) : (
        <div className="overflow-hidden rounded-xl border border-gray-100">
          <table className="w-full text-sm">
            <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
              <tr>
                <th className="px-4 py-2.5">Student</th>
                <th className="px-4 py-2.5">Monthly fee</th>
                <th className="px-4 py-2.5">Joined</th>
                <th className="px-4 py-2.5"></th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {group.activeStudents.map((s) => (
                <tr key={s.membershipId} className="hover:bg-gray-50 transition-colors">
                  <td className="px-4 py-2.5">
                    <Link href={`/app/students/${s.studentId}`}
                      className="font-medium text-gray-900 hover:text-indigo-600 transition-colors">
                      {s.fullName}
                    </Link>
                  </td>
                  <td className="px-4 py-2.5 text-gray-500">
                    {Number(s.effectiveMonthlyFee).toLocaleString()} UZS
                    {s.customMonthlyFee && (
                      <span className="ml-1 text-xs text-indigo-500">(custom)</span>
                    )}
                  </td>
                  <td className="px-4 py-2.5 text-gray-400 text-xs">
                    {s.joinedAt ? fmtInstant(s.joinedAt) : '—'}
                  </td>
                  <td className="px-4 py-2.5 text-right">
                    <button
                      onClick={() => handleRemove(s.studentId)}
                      disabled={removingId === s.studentId}
                      className="text-xs text-red-400 hover:text-red-600 disabled:opacity-50 transition-colors"
                    >
                      {removingId === s.studentId ? 'Removing…' : 'Remove'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {/* Add student */}
      <div className="rounded-xl border border-dashed border-gray-200 p-4">
        <p className="mb-3 text-xs font-medium text-gray-600">Add student to group</p>
        {addError && (
          <div className="mb-2 rounded-lg bg-red-50 border border-red-200 px-3 py-2 text-xs text-red-700">{addError}</div>
        )}
        <form onSubmit={handleAdd} className="flex flex-wrap gap-2">
          <select value={selectedId} onChange={(e) => setSelectedId(e.target.value)}
            className="input-base flex-1 min-w-48" disabled={adding}>
            <option value="">Select active student…</option>
            {eligible.map((s) => (
              <option key={s.id} value={s.id}>{s.fullName}</option>
            ))}
          </select>
          <input
            type="number" min="0.01" step="1000"
            value={customFee} onChange={(e) => setCustomFee(e.target.value)}
            placeholder="Custom fee (optional)"
            className="input-base w-44" disabled={adding}
          />
          <button type="submit" disabled={adding || !selectedId}
            className="btn-primary text-sm px-4 disabled:opacity-50">
            {adding ? 'Adding…' : 'Add'}
          </button>
        </form>
      </div>
    </div>
  );
}

// ─── Attendance summary panel ─────────────────────────────────────────────────

function AttendanceSummaryPanel({ groupId }: { groupId: string }) {
  const [data,    setData]    = useState<GroupAttendanceSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');

  useEffect(() => {
    getGroupAttendanceSummary(groupId)
      .then(setData)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load.'))
      .finally(() => setLoading(false));
  }, [groupId]);

  if (loading) return <p className="text-sm text-gray-400">Loading…</p>;
  if (error)   return <p className="text-sm text-red-500">{error}</p>;
  if (!data || data.lessons.length === 0) {
    return <p className="text-sm text-gray-400">No attendance data yet.</p>;
  }

  const recent = [...data.lessons]
    .sort((a, b) => b.lessonDate.localeCompare(a.lessonDate))
    .slice(0, 10);

  return (
    <div className="overflow-hidden rounded-xl border border-gray-100">
      <table className="w-full text-sm">
        <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
          <tr>
            <th className="px-4 py-2.5">Date</th>
            <th className="px-4 py-2.5 text-center">Present</th>
            <th className="px-4 py-2.5 text-center">Absent</th>
            <th className="px-4 py-2.5 text-center">Late</th>
            <th className="px-4 py-2.5 text-right">Rate</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-50">
          {recent.map((row) => (
            <tr key={row.lessonId} className="hover:bg-gray-50 transition-colors">
              <td className="px-4 py-2.5 text-gray-700">{fmtDate(row.lessonDate)}</td>
              <td className="px-4 py-2.5 text-center text-green-600">{row.presentCount}</td>
              <td className="px-4 py-2.5 text-center text-red-500">{row.absentCount}</td>
              <td className="px-4 py-2.5 text-center text-yellow-600">{row.lateCount}</td>
              <td className="px-4 py-2.5 text-right">
                <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                  row.attendancePercent >= 75
                    ? 'bg-green-50 text-green-700'
                    : 'bg-yellow-50 text-yellow-700'
                }`}>
                  {Math.round(row.attendancePercent)}%
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

// ─── Recent lessons panel ─────────────────────────────────────────────────────

function RecentLessonsPanel({ groupId }: { groupId: string }) {
  const [lessons, setLessons] = useState<LessonPageItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');

  useEffect(() => {
    getLessonsForGroup(groupId, { size: 10, page: 0 })
      .then((r) => setLessons(r.content))
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load.'))
      .finally(() => setLoading(false));
  }, [groupId]);

  if (loading) return <p className="text-sm text-gray-400">Loading…</p>;
  if (error)   return <p className="text-sm text-red-500">{error}</p>;
  if (lessons.length === 0) {
    return (
      <div className="text-center py-4">
        <p className="text-sm text-gray-400 mb-2">No lessons generated yet.</p>
        <Link href="/app/schedule" className="text-xs text-indigo-600 hover:underline">
          Go to Schedule to generate lessons →
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-2">
      {lessons.map((l) => (
        <div key={l.id} className="flex items-center justify-between rounded-lg border border-gray-100 px-4 py-2.5 hover:border-gray-200 transition-colors">
          <div>
            <p className="text-sm font-medium text-gray-800">{fmtDate(l.lessonDate)}</p>
            <p className="text-xs text-gray-400">{fmtTime(l.startDatetime)} – {fmtTime(l.endDatetime)}</p>
          </div>
          <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${LESSON_STATUS_COLORS[l.status] ?? 'bg-gray-100 text-gray-500'}`}>
            {l.status}
          </span>
        </div>
      ))}
    </div>
  );
}

// ─── Group info edit ──────────────────────────────────────────────────────────

function GroupInfoPanel({ group, onSaved }: { group: GroupDetail; onSaved: (g: GroupDetail) => void }) {
  const [name,           setName]           = useState(group.name);
  const [monthlyFee,     setMonthlyFee]     = useState(String(group.monthlyFee));
  const [paymentDueType, setPaymentDueType] = useState<PaymentDueType>(group.paymentDueType as PaymentDueType);
  const [duration,       setDuration]       = useState(String(group.lessonDurationMinutes));
  const [notes,          setNotes]          = useState(group.notes ?? '');
  const [saving,         setSaving]         = useState(false);
  const [error,          setError]          = useState('');
  const [saved,          setSaved]          = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(''); setSaved(false);
    if (!name.trim()) { setError('Name is required.'); return; }
    setSaving(true);
    try {
      const updated = await apiRequest<GroupDetail>(`/api/v1/groups/${group.id}`, {
        method: 'PATCH',
        body: {
          name: name.trim(),
          monthlyFee: parseFloat(monthlyFee),
          paymentDueType,
          lessonDurationMinutes: parseInt(duration) || 120,
          notes: notes.trim() || null,
        },
      });
      setSaved(true);
      onSaved(updated);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Update failed.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && (
        <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>
      )}
      {saved && (
        <div className="rounded-lg bg-green-50 border border-green-200 px-4 py-2 text-sm text-green-700">✅ Changes saved.</div>
      )}

      <div>
        <label className="mb-1 block text-xs font-medium text-gray-600">Group name *</label>
        <input value={name} onChange={(e) => setName(e.target.value)}
          className="input-base w-full" disabled={saving} />
      </div>

      <div className="grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Monthly fee (UZS)</label>
          <input type="number" min="0.01" step="1000" value={monthlyFee}
            onChange={(e) => setMonthlyFee(e.target.value)}
            className="input-base w-full" disabled={saving} />
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Payment due</label>
          <select value={paymentDueType} onChange={(e) => setPaymentDueType(e.target.value as PaymentDueType)}
            className="input-base w-full" disabled={saving}>
            {Object.entries(PAYMENT_DUE_LABELS).map(([k, v]) => (
              <option key={k} value={k}>{v}</option>
            ))}
          </select>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Lesson duration (min)</label>
          <input type="number" min="1" value={duration}
            onChange={(e) => setDuration(e.target.value)}
            className="input-base w-full" disabled={saving} />
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Notes</label>
          <input value={notes} onChange={(e) => setNotes(e.target.value)}
            className="input-base w-full" disabled={saving} />
        </div>
      </div>

      {/* Schedule display (read-only on detail — editing requires going back to create flow) */}
      <div>
        <p className="mb-2 text-xs font-medium text-gray-600">Weekly schedules</p>
        <div className="flex flex-wrap gap-2">
          {group.schedules.map((s) => (
            <span key={s.id}
              className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-medium text-indigo-700">
              {s.weekdayName} · {String(s.startTime)} – {String(s.endTime)}
            </span>
          ))}
        </div>
        <p className="mt-1 text-xs text-gray-400">
          To change schedules, create a new group or use the API directly (schedule replacement via PATCH is supported by the backend).
        </p>
      </div>

      <div className="flex justify-end pt-1">
        <button type="submit" disabled={saving}
          className="btn-primary text-sm disabled:opacity-60">
          {saving ? 'Saving…' : 'Save changes'}
        </button>
      </div>
    </form>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function GroupDetailPage() {
  const { id } = useParams<{ id: string }>();
  const router  = useRouter();

  const [group,   setGroup]   = useState<GroupDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');

  async function loadGroup() {
    try {
      const g = await getGroup(id);
      setGroup(g);
    } catch (err) {
      if (err instanceof ApiError && err.status === 404) {
        router.replace('/app/groups');
      } else {
        setError(err instanceof ApiError ? err.message : 'Failed to load group.');
      }
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { loadGroup(); }, [id]); // eslint-disable-line react-hooks/exhaustive-deps

  if (loading) {
    return (
      <div className="flex h-48 items-center justify-center">
        <div className="h-7 w-7 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
      </div>
    );
  }

  if (error || !group) {
    return (
      <div className="rounded-lg bg-red-50 border border-red-200 px-5 py-4 text-sm text-red-700">
        {error || 'Group not found.'}
      </div>
    );
  }

  return (
    <div className="max-w-3xl space-y-6">
      {/* Breadcrumb */}
      <nav className="flex items-center gap-2 text-sm text-gray-400">
        <Link href="/app/groups" className="hover:text-indigo-600 transition-colors">Groups</Link>
        <span>/</span>
        <span className="font-medium text-gray-700">{group.name}</span>
      </nav>

      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-gray-900">{group.name}</h1>
          <p className="text-sm text-gray-400">
            {group.activeStudents?.length ?? 0} active student{group.activeStudents?.length !== 1 ? 's' : ''} ·
            Created {fmtInstant(group.createdAt)}
          </p>
        </div>
        <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
          group.status === 'ACTIVE' ? 'bg-green-50 text-green-700' : 'bg-gray-100 text-gray-500'
        }`}>
          {group.status}
        </span>
      </div>

      {/* Group info */}
      <Section title="Group information">
        <GroupInfoPanel group={group} onSaved={setGroup} />
      </Section>

      {/* Students */}
      <Section title={`Students (${group.activeStudents.length})`}>
        <StudentsPanel group={group} onRefresh={loadGroup} />
      </Section>

      {/* Recent lessons */}
      <Section title="Recent lessons">
        <RecentLessonsPanel groupId={group.id} />
      </Section>

      {/* Attendance summary */}
      <Section title="Attendance summary (last 10 lessons)">
        <AttendanceSummaryPanel groupId={group.id} />
      </Section>
    </div>
  );
}
