'use client';

import { useEffect, useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import { getStudent, updateStudent, type StudentDetail, type StudentStatus } from '@/lib/api/students';
import { getStudentAttendanceHistory, type StudentAttendanceHistoryItem } from '@/lib/api/attendance';
import { ApiError } from '@/lib/api/client';

// ─── Helpers ─────────────────────────────────────────────────────────────────

const STATUS_BADGE: Record<StudentStatus, string> = {
  ACTIVE:   'bg-green-50 text-green-700',
  INACTIVE: 'bg-gray-100 text-gray-500',
};

const ATT_BADGE: Record<string, string> = {
  PRESENT: 'bg-green-50 text-green-700',
  ABSENT:  'bg-red-50 text-red-600',
  LATE:    'bg-yellow-50 text-yellow-700',
  EXCUSED: 'bg-gray-100 text-gray-500',
};

function fmtDate(s: string) {
  return new Date(s + 'T00:00:00').toLocaleDateString('en-US', {
    year: 'numeric', month: 'short', day: 'numeric',
  });
}
function fmtInstant(s: string) {
  return new Date(s).toLocaleDateString('en-US', {
    year: 'numeric', month: 'short', day: 'numeric',
  });
}

// ─── Edit form ────────────────────────────────────────────────────────────────

function EditForm({
  student,
  onSaved,
}: {
  student: StudentDetail;
  onSaved: (updated: StudentDetail) => void;
}) {
  const [firstName, setFirstName] = useState(student.firstName);
  const [lastName,  setLastName]  = useState(student.lastName);
  const [phone,     setPhone]     = useState(student.phone ?? '');
  const [notes,     setNotes]     = useState(student.notes ?? '');
  const [status,    setStatus]    = useState<StudentStatus>(student.status as StudentStatus);
  const [saving,    setSaving]    = useState(false);
  const [error,     setError]     = useState('');
  const [saved,     setSaved]     = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(''); setSaved(false);
    if (!firstName.trim()) { setError('First name is required.'); return; }
    if (!lastName.trim())  { setError('Last name is required.'); return; }
    setSaving(true);
    try {
      const updated = await updateStudent(student.id, {
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        phone: phone.trim() || undefined,
        notes: notes.trim() || undefined,
        status,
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

      <div className="grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">First name *</label>
          <input value={firstName} onChange={(e) => setFirstName(e.target.value)}
            className="input-base w-full" disabled={saving} />
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Last name *</label>
          <input value={lastName} onChange={(e) => setLastName(e.target.value)}
            className="input-base w-full" disabled={saving} />
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Phone</label>
          <input type="tel" value={phone} onChange={(e) => setPhone(e.target.value)}
            className="input-base w-full" placeholder="+998 90 123 45 67" disabled={saving} />
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-gray-600">Status</label>
          <select value={status} onChange={(e) => setStatus(e.target.value as StudentStatus)}
            className="input-base w-full" disabled={saving}>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
        </div>
      </div>

      <div>
        <label className="mb-1 block text-xs font-medium text-gray-600">Notes</label>
        <textarea value={notes} onChange={(e) => setNotes(e.target.value)}
          rows={3} className="input-base w-full resize-none" disabled={saving} />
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

// ─── Attendance history table ─────────────────────────────────────────────────

function AttendanceHistory({ studentId }: { studentId: string }) {
  const [history, setHistory] = useState<StudentAttendanceHistoryItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');

  useEffect(() => {
    getStudentAttendanceHistory(studentId)
      .then(setHistory)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load history.'))
      .finally(() => setLoading(false));
  }, [studentId]);

  const total    = history.length;
  const present  = history.filter((h) => h.status === 'PRESENT').length;
  const absent   = history.filter((h) => h.status === 'ABSENT').length;
  const rate     = total > 0 ? Math.round((present / total) * 100) : null;

  return (
    <div>
      {/* Summary chips */}
      {!loading && !error && total > 0 && (
        <div className="mb-4 flex flex-wrap gap-3 text-xs">
          <span className="rounded-full bg-gray-100 px-3 py-1 text-gray-600">
            {total} lesson{total !== 1 ? 's' : ''}
          </span>
          <span className="rounded-full bg-green-50 px-3 py-1 text-green-700">
            {present} present
          </span>
          <span className="rounded-full bg-red-50 px-3 py-1 text-red-600">
            {absent} absent
          </span>
          {rate !== null && (
            <span className={`rounded-full px-3 py-1 font-medium ${rate >= 75 ? 'bg-green-50 text-green-700' : 'bg-yellow-50 text-yellow-700'}`}>
              {rate}% attendance
            </span>
          )}
        </div>
      )}

      {error && (
        <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
      )}

      <div className="overflow-hidden rounded-xl border border-gray-100 bg-white shadow-sm">
        {loading ? (
          <div className="p-8 text-center text-sm text-gray-400">Loading history…</div>
        ) : history.length === 0 ? (
          <div className="p-8 text-center text-sm text-gray-400">No attendance records yet.</div>
        ) : (
          <table className="w-full text-sm">
            <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
              <tr>
                <th className="px-5 py-3">Date</th>
                <th className="px-5 py-3">Group</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3 hidden sm:table-cell">Notes</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {history.map((row) => (
                <tr key={row.attendanceId} className="hover:bg-gray-50 transition-colors">
                  <td className="px-5 py-3 font-medium text-gray-800">{fmtDate(row.lessonDate)}</td>
                  <td className="px-5 py-3 text-gray-500">{row.groupName ?? '—'}</td>
                  <td className="px-5 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${ATT_BADGE[row.status] ?? 'bg-gray-100 text-gray-500'}`}>
                      {row.status}
                    </span>
                  </td>
                  <td className="px-5 py-3 text-gray-400 text-xs hidden sm:table-cell">
                    {row.notes || '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function StudentDetailPage() {
  const { id } = useParams<{ id: string }>();
  const router  = useRouter();

  const [student, setStudent] = useState<StudentDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');

  useEffect(() => {
    getStudent(id)
      .then(setStudent)
      .catch((err) => {
        if (err instanceof ApiError && err.status === 404) {
          router.replace('/app/students');
        } else {
          setError(err instanceof ApiError ? err.message : 'Failed to load student.');
        }
      })
      .finally(() => setLoading(false));
  }, [id, router]);

  if (loading) {
    return (
      <div className="flex h-48 items-center justify-center">
        <div className="h-7 w-7 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
      </div>
    );
  }

  if (error || !student) {
    return (
      <div className="rounded-lg bg-red-50 border border-red-200 px-5 py-4 text-sm text-red-700">
        {error || 'Student not found.'}
      </div>
    );
  }

  return (
    <div className="max-w-3xl">
      {/* Breadcrumb */}
      <nav className="mb-5 flex items-center gap-2 text-sm text-gray-400">
        <Link href="/app/students" className="hover:text-indigo-600 transition-colors">Students</Link>
        <span>/</span>
        <span className="text-gray-700 font-medium">{student.fullName}</span>
      </nav>

      {/* Header */}
      <div className="mb-6 flex flex-wrap items-start justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-base font-bold text-indigo-600">
            {student.firstName[0]}{student.lastName[0]}
          </div>
          <div>
            <h1 className="text-xl font-bold text-gray-900">{student.fullName}</h1>
            <p className="text-sm text-gray-400">
              Added {fmtInstant(student.createdAt)}
              {student.hasUserAccount && (
                <span className="ml-2 rounded-full bg-indigo-50 px-2 py-0.5 text-xs text-indigo-600">
                  Has account
                </span>
              )}
            </p>
          </div>
        </div>
        <span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATUS_BADGE[student.status as StudentStatus] ?? 'bg-gray-100'}`}>
          {student.status}
        </span>
      </div>

      {/* Edit section */}
      <div className="mb-6 rounded-xl border border-gray-100 bg-white p-6 shadow-sm">
        <h2 className="mb-4 text-sm font-semibold text-gray-700">Student information</h2>
        <EditForm student={student} onSaved={setStudent} />
      </div>

      {/* Attendance history */}
      <div className="rounded-xl border border-gray-100 bg-white p-6 shadow-sm">
        <h2 className="mb-4 text-sm font-semibold text-gray-700">Attendance history</h2>
        <AttendanceHistory studentId={student.id} />
      </div>
    </div>
  );
}
