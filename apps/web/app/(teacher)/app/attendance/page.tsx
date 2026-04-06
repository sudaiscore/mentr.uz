'use client';

import { useEffect, useState } from 'react';
import { useSearchParams } from 'next/navigation';
import Link from 'next/link';
import {
  getLessonAttendance,
  bulkMarkAttendance,
  type LessonAttendanceData,
  type AttendanceStatus,
} from '@/lib/api/attendance';
import { getLessonCalendar, type LessonCalendarItem } from '@/lib/api/lessons';
import { listGroups, type GroupListItem } from '@/lib/api/groups';
import { ApiError } from '@/lib/api/client';

// ─── Constants ────────────────────────────────────────────────────────────────

const STATUS_OPTIONS: { value: AttendanceStatus; label: string; active: string; inactive: string }[] = [
  { value: 'PRESENT', label: 'Present', active: 'bg-green-50 text-green-700 border-transparent shadow-sm', inactive: 'bg-white text-gray-400 border-gray-200 hover:border-gray-300' },
  { value: 'ABSENT',  label: 'Absent',  active: 'bg-red-50 text-red-600 border-transparent shadow-sm',   inactive: 'bg-white text-gray-400 border-gray-200 hover:border-gray-300' },
  { value: 'LATE',    label: 'Late',    active: 'bg-yellow-50 text-yellow-700 border-transparent shadow-sm', inactive: 'bg-white text-gray-400 border-gray-200 hover:border-gray-300' },
  { value: 'EXCUSED', label: 'Excused', active: 'bg-gray-100 text-gray-600 border-transparent shadow-sm',  inactive: 'bg-white text-gray-400 border-gray-200 hover:border-gray-300' },
];

const BULK_OPTIONS: { value: AttendanceStatus; label: string; color: string }[] = [
  { value: 'PRESENT', label: 'All present', color: 'bg-green-50 text-green-700 border-green-100 hover:bg-green-100' },
  { value: 'ABSENT',  label: 'All absent',  color: 'bg-red-50 text-red-600 border-red-100 hover:bg-red-100' },
];

function fmtDate(s: string) {
  return new Date(s + 'T00:00:00').toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
}
function fmtTime(iso: string) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}
function todayStr() { return new Date().toISOString().slice(0, 10); }
function in7Days() {
  const d = new Date(); d.setDate(d.getDate() + 6);
  return d.toISOString().slice(0, 10);
}
function minus7Days() {
  const d = new Date(); d.setDate(d.getDate() - 7);
  return d.toISOString().slice(0, 10);
}

// ─── Attendance session ───────────────────────────────────────────────────────

function AttendanceSession({ lessonId, onClose }: { lessonId: string; onClose: () => void }) {
  const [data,   setData]   = useState<LessonAttendanceData | null>(null);
  const [loading,setLoading]= useState(true);
  const [error,  setError]  = useState('');
  const [marks,  setMarks]  = useState<Record<string, AttendanceStatus>>({});
  const [saving, setSaving] = useState(false);
  const [saved,  setSaved]  = useState(false);

  useEffect(() => {
    setLoading(true); setError(''); setData(null); setSaved(false);
    getLessonAttendance(lessonId)
      .then((res) => {
        setData(res);
        const existing: Record<string, AttendanceStatus> = {};
        for (const s of res.students) {
          if (s.status) existing[s.studentId] = s.status as AttendanceStatus;
        }
        setMarks(existing);
      })
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Lesson not found.'))
      .finally(() => setLoading(false));
  }, [lessonId]);

  function markAll(status: AttendanceStatus) {
    if (!data) return;
    const m: Record<string, AttendanceStatus> = {};
    data.students.forEach((s) => { m[s.studentId] = status; });
    setMarks(m);
  }

  async function handleSave() {
    if (!data) return;
    const items = data.students
      .filter((s) => marks[s.studentId] != null)
      .map((s) => ({ studentId: s.studentId, status: marks[s.studentId] as AttendanceStatus }));
    if (items.length === 0) { setError('Mark at least one student.'); return; }
    setSaving(true); setError('');
    try {
      await bulkMarkAttendance(lessonId, { items });
      setSaved(true);
      const fresh = await getLessonAttendance(lessonId);
      setData(fresh);
      const existing: Record<string, AttendanceStatus> = {};
      fresh.students.forEach((s) => { if (s.status) existing[s.studentId] = s.status as AttendanceStatus; });
      setMarks(existing);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to save.');
    } finally {
      setSaving(false);
    }
  }

  if (loading) return (
    <div className="flex h-40 items-center justify-center">
      <div className="h-6 w-6 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
    </div>
  );

  if (error && !data) return (
    <div className="space-y-3">
      <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
      <button onClick={onClose} className="btn-outline text-sm px-4 py-2">← Choose another lesson</button>
    </div>
  );

  if (!data) return null;

  const unmarkedCount = data.students.filter((s) => !marks[s.studentId]).length;
  const markedCount   = Object.keys(marks).length;

  return (
    <div className="space-y-4">
      {/* Lesson header */}
      <div className="flex items-start justify-between gap-3 rounded-xl border border-gray-100 bg-white p-4 shadow-sm">
        <div>
          <p className="font-semibold text-gray-900">
            {data.groupName
              ? <Link href={`/app/groups/${data.groupId}`} className="hover:text-indigo-600 transition-colors">{data.groupName}</Link>
              : 'No group'}
          </p>
          <p className="mt-0.5 text-xs text-gray-400">
            {fmtDate(data.lessonDate)}
            {data.startDatetime && ` · ${fmtTime(data.startDatetime)}`}
          </p>
        </div>
        <div className="flex items-center gap-3 shrink-0">
          <p className="text-xs text-gray-500">
            <span className="font-medium text-gray-800">{data.markedCount}</span>/{data.totalStudents} marked
            {unmarkedCount > 0 && (
              <span className="ml-1 text-yellow-600">· {unmarkedCount} remaining</span>
            )}
          </p>
          <button onClick={onClose}
            className="text-xs text-gray-400 hover:text-gray-700 border border-gray-200 rounded-lg px-2.5 py-1 hover:border-gray-300 transition-colors">
            ← Close
          </button>
        </div>
      </div>

      {/* Bulk actions */}
      <div className="flex flex-wrap items-center gap-2">
        <span className="text-xs font-medium text-gray-500">Quick fill:</span>
        {BULK_OPTIONS.map((opt) => (
          <button key={opt.value} onClick={() => markAll(opt.value)}
            className={`rounded-full border px-3 py-1 text-xs font-medium transition-colors ${opt.color}`}>
            {opt.label}
          </button>
        ))}
      </div>

      {/* Alerts */}
      {error && <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>}
      {saved && <div className="rounded-lg bg-green-50 border border-green-200 px-4 py-2 text-sm text-green-700">✅ Attendance saved.</div>}

      {/* Student table */}
      <div className="overflow-hidden rounded-xl border border-gray-100 bg-white shadow-sm">
        {data.students.length === 0 ? (
          <div className="p-10 text-center text-sm text-gray-400">No active students in this group.</div>
        ) : (
          <table className="w-full text-sm">
            <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
              <tr>
                <th className="px-5 py-3">Student</th>
                <th className="px-5 py-3">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {data.students.map((s) => (
                <tr key={s.studentId}
                  className={`transition-colors ${marks[s.studentId] ? '' : 'bg-yellow-50/40'} hover:bg-gray-50`}>
                  <td className="px-5 py-3">
                    <Link href={`/app/students/${s.studentId}`}
                      className="font-medium text-gray-900 hover:text-indigo-600 transition-colors">
                      {s.fullName}
                    </Link>
                  </td>
                  <td className="px-5 py-3">
                    <div className="flex flex-wrap gap-1.5">
                      {STATUS_OPTIONS.map((opt) => (
                        <button key={opt.value}
                          onClick={() => setMarks((m) => ({ ...m, [s.studentId]: opt.value }))}
                          className={`rounded-full px-3 py-1 text-xs font-medium border transition-all ${
                            marks[s.studentId] === opt.value ? opt.active : opt.inactive
                          }`}>
                          {opt.label}
                        </button>
                      ))}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Progress bar */}
      {data.totalStudents > 0 && (
        <div>
          <div className="mb-1 flex items-center justify-between text-xs text-gray-400">
            <span>{markedCount} of {data.totalStudents} students marked</span>
            <span>{Math.round((markedCount / data.totalStudents) * 100)}%</span>
          </div>
          <div className="h-1.5 w-full rounded-full bg-gray-100 overflow-hidden">
            <div
              className="h-full rounded-full bg-indigo-500 transition-all"
              style={{ width: `${(markedCount / data.totalStudents) * 100}%` }}
            />
          </div>
        </div>
      )}

      {/* Save */}
      <div className="flex justify-end">
        <button onClick={handleSave} disabled={saving}
          className="btn-primary text-sm disabled:opacity-60">
          {saving ? 'Saving…' : `Save attendance`}
        </button>
      </div>
    </div>
  );
}

// ─── Lesson picker ────────────────────────────────────────────────────────────

function LessonPicker({
  groups,
  onSelect,
}: { groups: GroupListItem[]; onSelect: (id: string) => void }) {
  const [groupId,  setGroupId]  = useState('');
  const [range,    setRange]    = useState<'past7' | 'today' | 'next7'>('today');
  const [lessons,  setLessons]  = useState<LessonCalendarItem[]>([]);
  const [loading,  setLoading]  = useState(false);
  const [error,    setError]    = useState('');
  const [manualId, setManualId] = useState('');

  function getRange() {
    const t = todayStr();
    if (range === 'past7') return { from: minus7Days(), to: t };
    if (range === 'next7') return { from: t, to: in7Days() };
    return { from: t, to: t };
  }

  async function fetchLessons() {
    setLoading(true); setError('');
    try {
      const { from, to } = getRange();
      const res = await getLessonCalendar({ from, to, groupId: groupId || undefined });
      setLessons(res.sort((a, b) => a.lessonDate.localeCompare(b.lessonDate)));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load lessons.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { fetchLessons(); }, [range, groupId]); // eslint-disable-line react-hooks/exhaustive-deps

  function handleManual(e: React.FormEvent) {
    e.preventDefault();
    const id = manualId.trim();
    if (id) onSelect(id);
  }

  const STATUS_LESSON: Record<string, string> = {
    SCHEDULED:   'bg-blue-50 text-blue-700',
    COMPLETED:   'bg-green-50 text-green-700',
    CANCELLED:   'bg-red-50 text-red-600 opacity-60',
    RESCHEDULED: 'bg-yellow-50 text-yellow-700',
  };

  return (
    <div className="space-y-4">
      {/* Filters */}
      <div className="flex flex-wrap gap-2">
        {/* Range tabs */}
        <div className="flex rounded-lg border border-gray-200 overflow-hidden text-xs">
          {(['past7', 'today', 'next7'] as const).map((r, i) => (
            <button key={r} onClick={() => setRange(r)}
              className={`px-3 py-2 font-medium border-r last:border-0 border-gray-200 transition-colors ${
                range === r ? 'bg-indigo-600 text-white' : 'bg-white text-gray-600 hover:bg-gray-50'
              }`}>
              {r === 'past7' ? 'Past 7d' : r === 'today' ? 'Today' : 'Next 7d'}
            </button>
          ))}
        </div>
        <select value={groupId} onChange={(e) => setGroupId(e.target.value)}
          className="input-base text-sm">
          <option value="">All groups</option>
          {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
        </select>
      </div>

      {/* Lesson list */}
      {error && <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>}

      <div className="overflow-hidden rounded-xl border border-gray-100 bg-white shadow-sm">
        {loading ? (
          <div className="p-8 text-center text-sm text-gray-400">Loading lessons…</div>
        ) : lessons.length === 0 ? (
          <div className="p-8 text-center">
            <p className="text-sm text-gray-600 font-medium mb-1">No lessons found</p>
            <p className="text-xs text-gray-400">
              Try a different range or{' '}
              <Link href="/app/schedule" className="text-indigo-600 hover:underline">generate lessons</Link>
              {' '}first.
            </p>
          </div>
        ) : (
          <div className="divide-y divide-gray-50">
            {lessons.map((lesson) => (
              <button
                key={lesson.id}
                onClick={() => onSelect(lesson.id)}
                disabled={lesson.status === 'CANCELLED'}
                className="w-full flex items-center justify-between px-5 py-3.5 text-left hover:bg-indigo-50 transition-colors disabled:opacity-40 disabled:cursor-not-allowed group"
              >
                <div>
                  <p className="text-sm font-medium text-gray-900 group-hover:text-indigo-700 transition-colors">
                    {lesson.groupName ?? 'No group'}
                  </p>
                  <p className="text-xs text-gray-400">
                    {fmtDate(lesson.lessonDate)} · {fmtTime(lesson.startDatetime)}
                  </p>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${STATUS_LESSON[lesson.status] ?? 'bg-gray-100 text-gray-500'}`}>
                    {lesson.status}
                  </span>
                  <svg className="h-4 w-4 text-gray-300 group-hover:text-indigo-500 transition-colors"
                    fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                    <path strokeLinecap="round" strokeLinejoin="round" d="M9 5l7 7-7 7" />
                  </svg>
                </div>
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Manual fallback */}
      <details className="rounded-xl border border-gray-100 bg-white shadow-sm">
        <summary className="cursor-pointer px-5 py-3 text-xs font-medium text-gray-400 hover:text-gray-600 select-none">
          Enter lesson ID manually
        </summary>
        <form onSubmit={handleManual} className="flex gap-2 px-5 pb-4">
          <input value={manualId} onChange={(e) => setManualId(e.target.value)}
            className="input-base flex-1 font-mono text-xs" placeholder="UUID…" />
          <button type="submit" className="btn-primary text-xs px-4">Load</button>
        </form>
      </details>
    </div>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function AttendancePage() {
  const searchParams = useSearchParams();
  const initialLessonId = searchParams.get('lessonId');

  const [groups,       setGroups]       = useState<GroupListItem[]>([]);
  const [activeLesson, setActiveLesson] = useState<string | null>(initialLessonId);

  useEffect(() => {
    listGroups({ size: 200 }).then((r) => setGroups(r.content)).catch(() => {});
  }, []);

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Attendance</h1>
          <p className="text-sm text-gray-500">Track student attendance per lesson.</p>
        </div>
        {activeLesson && (
          <button onClick={() => setActiveLesson(null)}
            className="btn-outline text-sm px-4 py-2">
            ← Select another lesson
          </button>
        )}
      </div>

      {activeLesson ? (
        <AttendanceSession
          key={activeLesson}
          lessonId={activeLesson}
          onClose={() => setActiveLesson(null)}
        />
      ) : (
        <LessonPicker groups={groups} onSelect={setActiveLesson} />
      )}
    </div>
  );
}
