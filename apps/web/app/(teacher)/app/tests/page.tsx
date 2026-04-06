'use client';

import { useEffect, useRef, useState } from 'react';
import {
  listTests,
  getTest,
  createTest,
  enterTestResults,
  getTestRanking,
  type TestListItem,
  type TestDetail,
  type TestResult,
  type TestRankingItem,
  type TestMode,
  type GradingType,
} from '@/lib/api/tests';
import { listGroups, type GroupListItem } from '@/lib/api/groups';
import { listStudents, type StudentListItem } from '@/lib/api/students';
import { ApiError } from '@/lib/api/client';

// ─── Helpers ─────────────────────────────────────────────────────────────────

function fmtDate(s: string) {
  return new Date(s + 'T00:00:00').toLocaleDateString('en-US', {
    month: 'short', day: 'numeric', year: 'numeric',
  });
}

const MODE_LABELS: Record<TestMode, string> = {
  ONLINE:  '🖥 Online',
  OFFLINE: '📝 Offline',
};

const GRADING_LABELS: Record<GradingType, string> = {
  SCORE:   'Score',
  PERCENT: 'Percent (%)',
};

// ─── Create Modal ─────────────────────────────────────────────────────────────

function CreateTestModal({
  groups,
  students,
  onClose,
  onCreated,
}: {
  groups: GroupListItem[];
  students: StudentListItem[];
  onClose: () => void;
  onCreated: (t: TestListItem) => void;
}) {
  const [title,       setTitle]       = useState('');
  const [testDate,    setTestDate]    = useState(new Date().toISOString().slice(0, 10));
  const [mode,        setMode]        = useState<TestMode>('OFFLINE');
  const [gradingType, setGradingType] = useState<GradingType>('SCORE');
  const [maxScore,    setMaxScore]    = useState('100');
  const [notes,       setNotes]       = useState('');
  const [target,      setTarget]      = useState<'group' | 'student'>('group');
  const [groupId,     setGroupId]     = useState('');
  const [studentId,   setStudentId]   = useState('');
  const [error,       setError]       = useState('');
  const [saving,      setSaving]      = useState(false);
  const titleRef = useRef<HTMLInputElement>(null);

  useEffect(() => { titleRef.current?.focus(); }, []);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    if (!title.trim())               { setError('Title is required.'); return; }
    if (!testDate)                   { setError('Test date is required.'); return; }
    if (!maxScore || parseFloat(maxScore) <= 0) { setError('Max score must be > 0.'); return; }
    if (target === 'group'   && !groupId)   { setError('Select a group.'); return; }
    if (target === 'student' && !studentId) { setError('Select a student.'); return; }

    setSaving(true);
    try {
      const test = await createTest({
        title: title.trim(),
        testDate,
        mode,
        gradingType,
        maxScore: parseFloat(maxScore),
        notes: notes.trim() || undefined,
        groupId:   target === 'group'   ? groupId   : undefined,
        studentId: target === 'student' ? studentId : undefined,
      });
      onCreated(test as TestListItem);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not create test.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
      <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
        <h2 className="mb-4 text-lg font-semibold text-gray-900">Create test</h2>
        {error && (
          <div className="mb-3 rounded-lg bg-red-50 border border-red-200 px-4 py-2 text-sm text-red-700">{error}</div>
        )}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Title *</label>
            <input ref={titleRef} value={title} onChange={(e) => setTitle(e.target.value)}
              className="input-base w-full" placeholder="Mid-term exam" disabled={saving} />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Test date *</label>
              <input type="date" value={testDate} onChange={(e) => setTestDate(e.target.value)}
                className="input-base w-full" disabled={saving} />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Max score *</label>
              <input type="number" min="0.01" step="0.01" value={maxScore}
                onChange={(e) => setMaxScore(e.target.value)}
                className="input-base w-full" disabled={saving} />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Mode</label>
              <select value={mode} onChange={(e) => setMode(e.target.value as TestMode)}
                className="input-base w-full" disabled={saving}>
                <option value="OFFLINE">Offline</option>
                <option value="ONLINE">Online</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-gray-600">Grading</label>
              <select value={gradingType} onChange={(e) => setGradingType(e.target.value as GradingType)}
                className="input-base w-full" disabled={saving}>
                <option value="SCORE">Score</option>
                <option value="PERCENT">Percent (%)</option>
              </select>
            </div>
          </div>

          {/* Target */}
          <div>
            <label className="mb-2 block text-xs font-medium text-gray-600">Assign to *</label>
            <div className="flex gap-2 mb-2">
              {(['group', 'student'] as const).map((t) => (
                <button key={t} type="button" onClick={() => setTarget(t)}
                  className={`rounded-full px-4 py-1.5 text-xs font-medium border transition-colors ${
                    target === t
                      ? 'bg-indigo-600 text-white border-indigo-600'
                      : 'bg-white text-gray-500 border-gray-200 hover:border-indigo-300'
                  }`}>
                  {t === 'group' ? 'Group' : 'Individual student'}
                </button>
              ))}
            </div>
            {target === 'group' ? (
              <select value={groupId} onChange={(e) => setGroupId(e.target.value)}
                className="input-base w-full" disabled={saving}>
                <option value="">Select group…</option>
                {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
              </select>
            ) : (
              <select value={studentId} onChange={(e) => setStudentId(e.target.value)}
                className="input-base w-full" disabled={saving}>
                <option value="">Select student…</option>
                {students.map((s) => <option key={s.id} value={s.id}>{s.fullName}</option>)}
              </select>
            )}
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Notes</label>
            <textarea value={notes} onChange={(e) => setNotes(e.target.value)}
              rows={2} className="input-base w-full resize-none" disabled={saving} />
          </div>

          <div className="flex justify-end gap-2 pt-1">
            <button type="button" onClick={onClose} className="btn-outline text-sm px-4 py-2">Cancel</button>
            <button type="submit" disabled={saving} className="btn-primary text-sm px-4 py-2 disabled:opacity-60">
              {saving ? 'Creating…' : 'Create test'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

// ─── Enter Results Panel ──────────────────────────────────────────────────────

function EnterResultsPanel({
  test,
  onSaved,
}: { test: TestDetail; onSaved: (results: TestResult[]) => void }) {
  // Build initial state from existing results
  type Row = { studentId: string; name: string; score: string; percent: string; comment: string };
  const [rows,   setRows]   = useState<Row[]>(() => {
    const existing = new Map(test.results.map((r) => [r.studentId, r]));
    // For group tests we just show existing results; individual test = single row
    if (test.results.length > 0) {
      return test.results.map((r) => ({
        studentId: r.studentId,
        name: `${r.studentFirstName} ${r.studentLastName}`,
        score: r.score != null ? String(r.score) : '',
        percent: r.percentValue != null ? String(r.percentValue) : '',
        comment: r.teacherComment ?? '',
      }));
    }
    // If no results yet and it's an individual test, show one row for the student
    if (test.studentId) {
      return [{ studentId: test.studentId, name: test.studentFullName ?? 'Student',
        score: '', percent: '', comment: '' }];
    }
    return [];
  });
  const [saving, setSaving] = useState(false);
  const [error,  setError]  = useState('');
  const [saved,  setSaved]  = useState(false);

  const isPercent = test.gradingType === 'PERCENT';
  const isScore   = test.gradingType === 'SCORE';

  function update(i: number, field: keyof Row, val: string) {
    setRows((prev) => prev.map((r, idx) => idx === i ? { ...r, [field]: val } : r));
  }

  async function handleSave() {
    setError(''); setSaved(false);
    const results = rows
      .filter((r) => r.score || r.percent)
      .map((r) => ({
        studentId: r.studentId,
        score:        r.score   ? parseFloat(r.score)   : undefined,
        percentValue: r.percent ? parseFloat(r.percent) : undefined,
        teacherComment: r.comment.trim() || undefined,
      }));
    if (results.length === 0) { setError('Enter at least one result.'); return; }
    setSaving(true);
    try {
      const updated = await enterTestResults(test.id, results);
      setSaved(true);
      onSaved(updated);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to save results.');
    } finally {
      setSaving(false);
    }
  }

  if (rows.length === 0) {
    return (
      <p className="text-sm text-gray-400">
        No students linked yet. Use &ldquo;Enter results for group&rdquo; after generating lessons.
        For group tests, the ranking computes after saving.
      </p>
    );
  }

  return (
    <div className="space-y-3">
      {error && <div className="rounded-lg bg-red-50 border border-red-200 px-3 py-2 text-xs text-red-700">{error}</div>}
      {saved && <div className="rounded-lg bg-green-50 border border-green-200 px-3 py-2 text-xs text-green-700">✅ Results saved. Ranking recomputed.</div>}

      <div className="overflow-x-auto rounded-xl border border-gray-100">
        <table className="w-full text-sm">
          <thead className="border-b border-gray-100 bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-500">
            <tr>
              <th className="px-3 py-2 text-left">Student</th>
              {isScore   && <th className="px-3 py-2 text-center">Score</th>}
              {isPercent && <th className="px-3 py-2 text-center">%</th>}
              <th className="px-3 py-2 text-center">Comment</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {rows.map((row, i) => (
              <tr key={row.studentId}>
                <td className="px-3 py-2 font-medium text-gray-800">{row.name}</td>
                {isScore && (
                  <td className="px-3 py-2">
                    <input type="number" value={row.score} onChange={(e) => update(i, 'score', e.target.value)}
                      className="input-base w-20 text-xs py-1" placeholder="0" disabled={saving} />
                  </td>
                )}
                {isPercent && (
                  <td className="px-3 py-2">
                    <input type="number" min="0" max="100" value={row.percent}
                      onChange={(e) => update(i, 'percent', e.target.value)}
                      className="input-base w-20 text-xs py-1" placeholder="0" disabled={saving} />
                  </td>
                )}
                <td className="px-3 py-2">
                  <input value={row.comment} onChange={(e) => update(i, 'comment', e.target.value)}
                    className="input-base w-full text-xs py-1" placeholder="optional" disabled={saving} />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="flex justify-end">
        <button onClick={handleSave} disabled={saving}
          className="btn-primary text-sm disabled:opacity-60">
          {saving ? 'Saving…' : 'Save results'}
        </button>
      </div>
    </div>
  );
}

// ─── Ranking Panel ────────────────────────────────────────────────────────────

function RankingPanel({ testId }: { testId: string }) {
  const [ranking, setRanking] = useState<TestRankingItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');

  useEffect(() => {
    getTestRanking(testId)
      .then(setRanking)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load ranking.'))
      .finally(() => setLoading(false));
  }, [testId]);

  if (loading) return <p className="text-sm text-gray-400">Loading ranking…</p>;
  if (error)   return <p className="text-sm text-red-500">{error}</p>;
  if (ranking.length === 0) return <p className="text-sm text-gray-400">No results recorded yet.</p>;

  const medalEmoji = (rank: number) => rank === 1 ? '🥇' : rank === 2 ? '🥈' : rank === 3 ? '🥉' : `#${rank}`;

  return (
    <div className="overflow-hidden rounded-xl border border-gray-100">
      <table className="w-full text-sm">
        <thead className="border-b border-gray-100 bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-500">
          <tr>
            <th className="px-3 py-2 text-left">Rank</th>
            <th className="px-3 py-2 text-left">Student</th>
            <th className="px-3 py-2 text-right">Score</th>
            <th className="px-3 py-2 text-right hidden sm:table-cell">Comment</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-50">
          {ranking.map((r) => (
            <tr key={r.studentId} className={r.rank <= 3 ? 'bg-yellow-50/30' : ''}>
              <td className="px-3 py-2 font-bold text-gray-700">{medalEmoji(r.rank)}</td>
              <td className="px-3 py-2 font-medium text-gray-800">
                {r.studentFirstName} {r.studentLastName}
              </td>
              <td className="px-3 py-2 text-right font-semibold text-gray-900">
                {r.percentValue != null ? `${r.percentValue}%` : r.score ?? '—'}
              </td>
              <td className="px-3 py-2 text-right text-xs text-gray-400 hidden sm:table-cell">
                {r.teacherComment || '—'}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

// ─── Test Detail Panel ────────────────────────────────────────────────────────

type DetailTab = 'results' | 'ranking';

function TestDetailPanel({
  id,
  onClose,
}: { id: string; onClose: () => void }) {
  const [test,    setTest]    = useState<TestDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error,   setError]   = useState('');
  const [tab,     setTab]     = useState<DetailTab>('results');

  useEffect(() => {
    getTest(id)
      .then(setTest)
      .catch((err) => setError(err instanceof ApiError ? err.message : 'Failed to load.'))
      .finally(() => setLoading(false));
  }, [id]);

  return (
    <div className="fixed inset-y-0 right-0 z-40 flex w-full max-w-lg flex-col border-l border-gray-100 bg-white shadow-2xl">
      {/* Header */}
      <div className="flex items-center justify-between border-b border-gray-100 px-5 py-4">
        <h2 className="font-semibold text-gray-900">Test detail</h2>
        <button onClick={onClose} className="text-gray-400 hover:text-gray-700 text-xl leading-none">×</button>
      </div>

      <div className="flex-1 overflow-y-auto p-5">
        {loading ? (
          <div className="flex h-32 items-center justify-center text-sm text-gray-400">Loading…</div>
        ) : error ? (
          <div className="rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>
        ) : test ? (
          <div className="space-y-5">
            {/* Info */}
            <div>
              <h3 className="font-semibold text-gray-900 mb-2">{test.title}</h3>
              <div className="flex flex-wrap gap-2 text-xs">
                <span className="rounded-full bg-gray-100 px-2.5 py-1 text-gray-600">
                  📅 {fmtDate(test.testDate)}
                </span>
                <span className="rounded-full bg-gray-100 px-2.5 py-1 text-gray-600">
                  {MODE_LABELS[test.mode as TestMode]}
                </span>
                <span className="rounded-full bg-gray-100 px-2.5 py-1 text-gray-600">
                  {GRADING_LABELS[test.gradingType as GradingType]} / Max: {test.maxScore}
                </span>
                <span className="rounded-full bg-indigo-50 px-2.5 py-1 text-indigo-700">
                  🎯 {test.groupName ?? test.studentFullName ?? '—'}
                </span>
              </div>
              {test.notes && <p className="mt-2 text-sm text-gray-600">{test.notes}</p>}
            </div>

            {/* Tabs */}
            <div className="flex gap-1 rounded-lg bg-gray-100 p-1">
              {(['results', 'ranking'] as DetailTab[]).map((t) => (
                <button key={t} onClick={() => setTab(t)}
                  className={`flex-1 rounded-md px-3 py-1.5 text-xs font-medium transition-colors ${
                    tab === t ? 'bg-white shadow-sm text-gray-900' : 'text-gray-500 hover:text-gray-700'
                  }`}>
                  {t === 'results' ? `Enter results (${test.resultCount})` : '🏆 Ranking'}
                </button>
              ))}
            </div>

            {tab === 'results' && (
              <EnterResultsPanel
                test={test}
                onSaved={(updated) => {
                  setTest((prev) => prev ? { ...prev, results: updated, resultCount: updated.length } : prev);
                }}
              />
            )}
            {tab === 'ranking' && <RankingPanel testId={test.id} />}
          </div>
        ) : null}
      </div>
    </div>
  );
}

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function TestsPage() {
  const [tests,      setTests]      = useState<TestListItem[]>([]);
  const [total,      setTotal]      = useState(0);
  const [page,       setPage]       = useState(0);
  const [loading,    setLoading]    = useState(true);
  const [error,      setError]      = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [activeId,   setActiveId]   = useState<string | null>(null);
  const [groups,     setGroups]     = useState<GroupListItem[]>([]);
  const [students,   setStudents]   = useState<StudentListItem[]>([]);
  const [filterGroup,  setFilterGroup]  = useState('');
  const [filterStudent,setFilterStudent]= useState('');

  const SIZE = 20;

  useEffect(() => {
    Promise.allSettled([
      listGroups({ size: 200 }),
      listStudents({ status: 'ACTIVE', size: 200 }),
    ]).then(([g, s]) => {
      if (g.status === 'fulfilled') setGroups(g.value.content);
      if (s.status === 'fulfilled') setStudents(s.value.content);
    });
  }, []);

  async function load(pg = page, gId = filterGroup, sId = filterStudent) {
    setLoading(true); setError('');
    try {
      const res = await listTests({
        page: pg, size: SIZE,
        groupId:   gId || undefined,
        studentId: sId || undefined,
      });
      setTests(res.content);
      setTotal(res.totalElements);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load tests.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const totalPages = Math.ceil(total / SIZE);

  return (
    <div>
      {/* Header */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Tests</h1>
          <p className="text-sm text-gray-500">{total > 0 ? `${total} test${total !== 1 ? 's' : ''}` : 'Create and grade tests'}</p>
        </div>
        <button onClick={() => setShowCreate(true)} className="btn-primary text-sm">
          + Create test
        </button>
      </div>

      {/* Filters */}
      <div className="mb-4 flex flex-wrap gap-2">
        <select value={filterGroup} onChange={(e) => { setFilterGroup(e.target.value); setPage(0); load(0, e.target.value, filterStudent); }}
          className="input-base">
          <option value="">All groups</option>
          {groups.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
        </select>
        <select value={filterStudent} onChange={(e) => { setFilterStudent(e.target.value); setPage(0); load(0, filterGroup, e.target.value); }}
          className="input-base">
          <option value="">All students</option>
          {students.map((s) => <option key={s.id} value={s.id}>{s.fullName}</option>)}
        </select>
        {(filterGroup || filterStudent) && (
          <button onClick={() => { setFilterGroup(''); setFilterStudent(''); setPage(0); load(0, '', ''); }}
            className="text-xs text-gray-400 hover:text-gray-700">
            ✕ Clear
          </button>
        )}
      </div>

      {error && <div className="mb-4 rounded-lg bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700">{error}</div>}

      {/* List */}
      <div className="rounded-xl border border-gray-100 bg-white shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-12 text-center text-sm text-gray-400">Loading…</div>
        ) : tests.length === 0 ? (
          <div className="p-12 text-center">
            <p className="mb-1 text-3xl">🧪</p>
            <p className="text-sm font-medium text-gray-600">No tests yet</p>
            <p className="text-sm text-gray-400">Create your first test to start tracking results.</p>
          </div>
        ) : (
          <table className="w-full text-sm">
            <thead className="border-b border-gray-100 bg-gray-50 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">
              <tr>
                <th className="px-5 py-3">Title</th>
                <th className="px-5 py-3">Target</th>
                <th className="px-5 py-3">Date</th>
                <th className="px-5 py-3 hidden md:table-cell">Mode</th>
                <th className="px-5 py-3 hidden md:table-cell">Grading</th>
                <th className="px-5 py-3 text-right">Results</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-50">
              {tests.map((t) => (
                <tr key={t.id}
                  onClick={() => setActiveId(t.id)}
                  className="cursor-pointer hover:bg-indigo-50 transition-colors">
                  <td className="px-5 py-3 font-medium text-gray-900">{t.title}</td>
                  <td className="px-5 py-3">
                    {t.groupName ? (
                      <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-xs font-medium text-indigo-700">
                        {t.groupName}
                      </span>
                    ) : t.studentFullName ? (
                      <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs text-gray-600">
                        {t.studentFullName}
                      </span>
                    ) : '—'}
                  </td>
                  <td className="px-5 py-3 text-gray-400">{fmtDate(t.testDate)}</td>
                  <td className="px-5 py-3 text-gray-500 hidden md:table-cell text-xs">
                    {MODE_LABELS[t.mode as TestMode] ?? t.mode}
                  </td>
                  <td className="px-5 py-3 text-gray-500 hidden md:table-cell text-xs">
                    {GRADING_LABELS[t.gradingType as GradingType] ?? t.gradingType} / {String(t.maxScore)}
                  </td>
                  <td className="px-5 py-3 text-right">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${t.resultCount > 0 ? 'bg-green-50 text-green-700' : 'bg-gray-100 text-gray-400'}`}>
                      {t.resultCount}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="mt-4 flex items-center justify-between text-sm text-gray-500">
          <span>Page {page + 1} of {totalPages}</span>
          <div className="flex gap-2">
            <button onClick={() => { const p = page - 1; setPage(p); load(p); }} disabled={page === 0}
              className="btn-outline px-3 py-1.5 text-xs disabled:opacity-40">← Prev</button>
            <button onClick={() => { const p = page + 1; setPage(p); load(p); }} disabled={page >= totalPages - 1}
              className="btn-outline px-3 py-1.5 text-xs disabled:opacity-40">Next →</button>
          </div>
        </div>
      )}

      {/* Detail panel backdrop */}
      {activeId && (
        <>
          <div className="fixed inset-0 z-30 bg-black/10" onClick={() => setActiveId(null)} />
          <TestDetailPanel id={activeId} onClose={() => setActiveId(null)} />
        </>
      )}

      {/* Create modal */}
      {showCreate && (
        <CreateTestModal
          groups={groups}
          students={students}
          onClose={() => setShowCreate(false)}
          onCreated={(t) => {
            setShowCreate(false);
            setTests((prev) => [t, ...prev]);
            setTotal((n) => n + 1);
          }}
        />
      )}
    </div>
  );
}
