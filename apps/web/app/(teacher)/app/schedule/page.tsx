'use client';

import { useEffect, useState } from 'react';
import {
  getLessonCalendar,
  generateLessons,
  type LessonCalendarItem,
  type LessonStatus,
} from '@/lib/api/lessons';
import { listGroups, type GroupListItem } from '@/lib/api/groups';
import { ApiError } from '@/lib/api/client';

const STATUS_COLORS: Record<LessonStatus, string> = {
  SCHEDULED:   'bg-blue-50 text-blue-700 border-blue-100',
  COMPLETED:   'bg-green-50 text-green-700 border-green-100',
  CANCELLED:   'bg-red-50 text-red-600 border-red-100',
  RESCHEDULED: 'bg-yellow-50 text-yellow-700 border-yellow-100',
};

const WEEKDAY_ABBR = ['', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

function todayStr() { return new Date().toISOString().slice(0, 10); }
function in30Days()  {
  const d = new Date();
  d.setDate(d.getDate() + 29);
  return d.toISOString().slice(0, 10);
}

function fmtTime(iso: string) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}
function fmtDate(dateStr: string) {
  return new Date(dateStr + 'T00:00:00').toLocaleDateString('en-US', {
    weekday: 'short', month: 'short', day: 'numeric',
  });
}

// Group calendar items by date
function groupByDate(lessons: LessonCalendarItem[]) {
  const map = new Map<string, LessonCalendarItem[]>();
  for (const l of lessons) {
    const existing = map.get(l.lessonDate) ?? [];
    existing.push(l);
    map.set(l.lessonDate, existing);
  }
  return map;
}

export default function SchedulePage() {
  const [from,     setFrom]     = useState(todayStr());
  const [to,       setTo]       = useState(in30Days());
  const [groupId,  setGroupId]  = useState('');
  const [groups,   setGroups]   = useState<GroupListItem[]>([]);
  const [lessons,  setLessons]  = useState<LessonCalendarItem[]>([]);
  const [loading,  setLoading]  = useState(true);
  const [error,    setError]    = useState('');

  // Generate panel
  const [genGroupId, setGenGroupId] = useState('');
  const [genFrom,    setGenFrom]    = useState(todayStr());
  const [genTo,      setGenTo]      = useState(in30Days());
  const [genResult,  setGenResult]  = useState<string | null>(null);
  const [generating, setGenerating] = useState(false);
  const [genError,   setGenError]   = useState('');

  // Load groups for filter
  useEffect(() => {
    listGroups({ size: 100 }).then((r) => setGroups(r.content)).catch(() => {});
  }, []);

  async function loadCalendar(f = from, t = to, g = groupId) {
    setLoading(true); setError('');
    try {
      const res = await getLessonCalendar({ from: f, to: t, groupId: g || undefined });
      setLessons(res);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load lessons.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { loadCalendar(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  async function handleGenerate(e: React.FormEvent) {
    e.preventDefault();
    setGenError(''); setGenResult(null);
    if (!genGroupId) { setGenError('Select a group.'); return; }
    setGenerating(true);
    try {
      const r = await generateLessons({ groupId: genGroupId, fromDate: genFrom, toDate: genTo });
      setGenResult(`✅ ${r.generatedCount} lessons generated, ${r.skippedCount} skipped.`);
      loadCalendar(); // refresh
    } catch (err) {
      setGenError(err instanceof ApiError ? err.message : 'Generation failed.');
    } finally {
      setGenerating(false);
    }
  }

  const byDate = groupByDate(lessons);
  const sortedDates = [...byDate.keys()].sort();

  return (
    <div>
      <h1 className="mb-1 text-2xl font-bold text-gray-900">Schedule</h1>
      <p className="mb-6 text-sm text-gray-500">View and manage lesson schedules by group.</p>

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Calendar column */}
        <div className="lg:col-span-2">
          {/* Filters */}
          <div className="mb-4 flex flex-wrap gap-2">
            <input type="date" value={from} onChange={(e) => setFrom(e.target.value)}
              className="input-base" />
            <span className="flex items-center text-gray-400 text-sm">→</span>
            <input type="date" value={to} onChange={(e) => setTo(e.target.value)}
              className="input-base" />
            <select value={groupId} onChange={(e) => setGroupId(e.target.value)} className="input-base flex-1 min-w-36">
              <option value="">All groups</option>
              {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
            </select>
            <button onClick={() => loadCalendar(from, to, groupId)} className="btn-outline text-sm px-4 py-2">
              Apply
            </button>
          </div>

          {/* Lesson list */}
          {error && (
            <div className="mb-4 rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
          )}
          <div className="rounded-xl border border-gray-100 bg-white shadow-sm overflow-hidden">
            {loading ? (
              <div className="p-12 text-center text-sm text-gray-400">Loading…</div>
            ) : sortedDates.length === 0 ? (
              <div className="p-12 text-center">
                <p className="text-3xl mb-2">📅</p>
                <p className="text-sm font-medium text-gray-600">No lessons in this date range</p>
                <p className="text-xs text-gray-400 mt-1 mb-4">
                  {groups.length === 0
                    ? 'Create a group with a weekly schedule first.'
                    : 'Use “Generate lessons” on the right to create lessons from your group schedules.'}
                </p>
                {groups.length === 0 && (
                  <a href="/app/groups" className="btn-primary text-sm inline-block">Create a group</a>
                )}
              </div>
            ) : (
              <div className="divide-y divide-gray-50">
                {sortedDates.map((date) => (
                  <div key={date} className="px-5 py-4">
                    <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-gray-400">
                      {fmtDate(date)}
                    </p>
                    <div className="space-y-2">
                      {(byDate.get(date) ?? []).map((lesson) => (
                        <div key={lesson.id}
                          className={`flex items-center justify-between rounded-lg border px-4 py-2.5 ${STATUS_COLORS[lesson.status] ?? 'bg-gray-50 text-gray-600'}`}>
                          <div>
                            <p className="text-sm font-medium">
                              {lesson.groupId ? (
                                <a href={`/app/groups/${lesson.groupId}`}
                                  className="hover:underline transition-opacity opacity-90 hover:opacity-100">
                                  {lesson.groupName ?? 'No group'}
                                </a>
                              ) : (lesson.groupName ?? 'No group')}
                              &nbsp;
                              <span className="text-xs font-normal opacity-70">
                                ({WEEKDAY_ABBR[lesson.weekday]})
                              </span>
                            </p>
                            <p className="text-xs opacity-80">
                              {fmtTime(lesson.startDatetime)} – {fmtTime(lesson.endDatetime)}
                            </p>
                          </div>
                          <div className="flex items-center gap-2">
                            <span className="text-xs font-medium opacity-80">{lesson.status}</span>
                            {lesson.status === 'SCHEDULED' && (
                              <a href={`/app/attendance?lessonId=${lesson.id}`}
                                className="rounded-md border border-current px-2 py-0.5 text-xs font-medium opacity-80 hover:opacity-100 transition-opacity">
                                Mark ✓
                              </a>
                            )}
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Generate panel */}
        <div>
          <div className="rounded-xl border border-gray-100 bg-white p-5 shadow-sm">
            <h2 className="mb-4 font-semibold text-gray-900 text-sm">Generate lessons</h2>
            <p className="mb-4 text-xs text-gray-500">
              Generates lesson slots from a group&apos;s weekly schedule within a date range.
              Existing slots are skipped.
            </p>
            {genError && (
              <div className="mb-3 rounded-lg bg-red-50 border border-red-200 px-3 py-2 text-xs text-red-700">{genError}</div>
            )}
            {genResult && (
              <div className="mb-3 rounded-lg bg-green-50 border border-green-200 px-3 py-2 text-xs text-green-700">{genResult}</div>
            )}
            <form onSubmit={handleGenerate} className="space-y-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-gray-600">Group *</label>
                <select value={genGroupId} onChange={(e) => setGenGroupId(e.target.value)}
                  className="input-base w-full" disabled={generating}>
                  <option value="">Select group…</option>
                  {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-gray-600">From</label>
                <input type="date" value={genFrom} onChange={(e) => setGenFrom(e.target.value)}
                  className="input-base w-full" disabled={generating} />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-gray-600">To</label>
                <input type="date" value={genTo} onChange={(e) => setGenTo(e.target.value)}
                  className="input-base w-full" disabled={generating} />
              </div>
              <button type="submit" disabled={generating || groups.length === 0}
                className="btn-primary w-full justify-center text-sm disabled:opacity-60">
                {generating ? 'Generating…' : 'Generate lessons'}
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
