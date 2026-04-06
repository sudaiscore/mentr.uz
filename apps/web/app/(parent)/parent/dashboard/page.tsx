'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { getStudentAttendanceHistory } from '@/lib/api/attendance';
import { listHomework } from '@/lib/api/homework';
import { listParentChildren, type ParentChild } from '@/lib/api/parents';
import { getTest, listTests } from '@/lib/api/tests';

interface LatestTestSummary {
  title: string;
  scoreLabel: string;
  rankLabel: string | null;
  testDate: string;
}

interface ChildDashboardSummary {
  child: ParentChild;
  attendanceRate: number | null;
  homeworkCount: number | null;
  latestTest: LatestTestSummary | null;
  partialData: boolean;
}

function getTimeValue(value?: string | null) {
  if (!value) return 0;
  const normalized = value.includes('T') ? value : `${value}T00:00:00`;
  return new Date(normalized).getTime();
}

function formatShortDate(value?: string | null) {
  if (!value) return '—';
  const date = value.includes('T') ? new Date(value) : new Date(`${value}T00:00:00`);
  return date.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

function computeAttendanceRate(
  history: Awaited<ReturnType<typeof getStudentAttendanceHistory>>,
): number | null {
  if (history.length === 0) return null;
  const attended = history.filter(
    (item) => item.status === 'PRESENT' || item.status === 'LATE',
  ).length;
  return Math.round((attended / history.length) * 100);
}

function formatTestScoreLabel(result: { score: number | null; percentValue: number | null }) {
  if (result.percentValue != null) return `${result.percentValue}%`;
  if (result.score != null) return `${result.score}`;
  return 'Recorded';
}

async function buildChildSummary(child: ParentChild): Promise<ChildDashboardSummary> {
  const [attendanceResult, homeworkResult, testsResult] = await Promise.allSettled([
    getStudentAttendanceHistory(child.id),
    listHomework({ studentId: child.id, page: 0, size: 20 }),
    listTests({ studentId: child.id, page: 0, size: 5 }),
  ]);

  let latestTest: LatestTestSummary | null = null;
  let partialData =
    attendanceResult.status === 'rejected' ||
    homeworkResult.status === 'rejected' ||
    testsResult.status === 'rejected';

  if (testsResult.status === 'fulfilled' && testsResult.value.content.length > 0) {
    const latestTestItem = [...testsResult.value.content].sort(
      (a, b) => getTimeValue(b.testDate) - getTimeValue(a.testDate),
    )[0];
    if (latestTestItem) {
      try {
        const detail = await getTest(latestTestItem.id);
        const result = detail.results.find((item) => item.studentId === child.id) ?? null;
        latestTest = {
          title: latestTestItem.title,
          scoreLabel: result ? formatTestScoreLabel(result) : 'Pending',
          rankLabel: result?.rankInGroup != null ? `#${result.rankInGroup}` : null,
          testDate: latestTestItem.testDate,
        };
      } catch {
        partialData = true;
        latestTest = {
          title: latestTestItem.title,
          scoreLabel: 'Unavailable',
          rankLabel: null,
          testDate: latestTestItem.testDate,
        };
      }
    }
  }

  return {
    child,
    attendanceRate:
      attendanceResult.status === 'fulfilled'
        ? computeAttendanceRate(attendanceResult.value)
        : null,
    homeworkCount:
      homeworkResult.status === 'fulfilled' ? homeworkResult.value.totalElements : null,
    latestTest,
    partialData,
  };
}

function SummaryMetric({
  label,
  value,
  tone = 'slate',
  helper,
}: {
  label: string;
  value: string;
  tone?: 'emerald' | 'amber' | 'slate';
  helper?: string;
}) {
  const toneClasses = {
    emerald: 'bg-emerald-50 text-emerald-700 border-emerald-100',
    amber: 'bg-amber-50 text-amber-700 border-amber-100',
    slate: 'bg-slate-50 text-slate-700 border-slate-100',
  } as const;

  return (
    <div className={`rounded-2xl border p-4 ${toneClasses[tone]}`}>
      <p className="text-xs font-semibold uppercase tracking-[0.18em] opacity-80">{label}</p>
      <p className="mt-3 text-2xl font-semibold">{value}</p>
      {helper ? <p className="mt-2 text-xs opacity-80">{helper}</p> : null}
    </div>
  );
}

export default function ParentDashboardPage() {
  const [summaries, setSummaries] = useState<ChildDashboardSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;

    async function loadDashboard() {
      setLoading(true);
      setError('');

      try {
        const children = await listParentChildren();
        const sortedChildren = [...children].sort((a, b) =>
          a.fullName.localeCompare(b.fullName),
        );
        const loaded = await Promise.all(sortedChildren.map((child) => buildChildSummary(child)));
        if (!cancelled) {
          setSummaries(loaded);
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : 'Could not load your children right now.',
          );
          setSummaries([]);
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadDashboard();

    return () => {
      cancelled = true;
    };
  }, []);

  const attendanceValues = summaries
    .map((item) => item.attendanceRate)
    .filter((value): value is number => value != null);
  const homeworkValues = summaries
    .map((item) => item.homeworkCount)
    .filter((value): value is number => value != null);
  const averageAttendance =
    attendanceValues.length > 0
      ? Math.round(attendanceValues.reduce((sum, value) => sum + value, 0) / attendanceValues.length)
      : null;
  const totalHomework = homeworkValues.reduce((sum, value) => sum + value, 0);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-2xl font-semibold text-gray-900">Dashboard</h2>
          <p className="mt-1 text-sm text-gray-500">
            See your children, their recent activity, and simple academic snapshots.
          </p>
        </div>
        <Link
          href="/parent/children"
          className="rounded-xl border border-emerald-200 bg-white px-4 py-2 text-sm font-medium text-emerald-700 transition-colors hover:bg-emerald-50"
        >
          View all children
        </Link>
      </div>

      <div className="grid gap-4 md:grid-cols-3">
        <SummaryMetric
          label="Children"
          value={String(summaries.length)}
          tone="emerald"
          helper="Linked to your parent account"
        />
        <SummaryMetric
          label="Avg Attendance"
          value={averageAttendance != null ? `${averageAttendance}%` : '—'}
          tone="slate"
          helper="Based on recorded attendance history"
        />
        <SummaryMetric
          label="Homework"
          value={homeworkValues.length > 0 ? String(totalHomework) : '—'}
          tone="amber"
          helper="Assignments currently visible in the system"
        />
      </div>

      {error ? (
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      ) : null}

      {loading ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
          Loading your parent dashboard…
        </div>
      ) : summaries.length === 0 ? (
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center shadow-sm">
          <p className="text-3xl">👨‍👩‍👧</p>
          <h3 className="mt-3 text-lg font-semibold text-gray-900">No children linked yet</h3>
          <p className="mt-2 text-sm text-gray-500">
            Once your account is connected to one or more students, they will appear here.
          </p>
        </div>
      ) : (
        <div className="grid gap-4 xl:grid-cols-2">
          {summaries.map((summary) => (
            <article
              key={summary.child.id}
              className="rounded-3xl border border-gray-100 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-[0.2em] text-emerald-600">
                    Child Overview
                  </p>
                  <h3 className="mt-1 text-xl font-semibold text-gray-900">
                    {summary.child.fullName}
                  </h3>
                  <p className="mt-1 text-sm text-gray-500">
                    {summary.child.phone || 'No phone number'}
                  </p>
                </div>
                <Link
                  href={`/parent/children/${summary.child.id}`}
                  className="rounded-xl bg-gray-900 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-gray-800"
                >
                  Open detail
                </Link>
              </div>

              <div className="mt-5 grid gap-3 sm:grid-cols-3">
                <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Attendance
                  </p>
                  <p className="mt-3 text-2xl font-semibold text-gray-900">
                    {summary.attendanceRate != null ? `${summary.attendanceRate}%` : '—'}
                  </p>
                  <p className="mt-2 text-xs text-gray-500">Recorded lessons only</p>
                </div>

                <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Homework
                  </p>
                  <p className="mt-3 text-2xl font-semibold text-gray-900">
                    {summary.homeworkCount != null ? summary.homeworkCount : '—'}
                  </p>
                  <p className="mt-2 text-xs text-gray-500">Assignments visible to parents</p>
                </div>

                <div className="rounded-2xl border border-gray-100 bg-gray-50 p-4">
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
                    Latest Test
                  </p>
                  <p className="mt-3 text-lg font-semibold text-gray-900">
                    {summary.latestTest?.scoreLabel ?? '—'}
                  </p>
                  <p className="mt-2 text-xs text-gray-500">
                    {summary.latestTest
                      ? `${summary.latestTest.title}${summary.latestTest.rankLabel ? ` · ${summary.latestTest.rankLabel}` : ''}`
                      : 'No test data yet'}
                  </p>
                </div>
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3 text-sm text-gray-500">
                <p>
                  Latest test date:{' '}
                  <span className="font-medium text-gray-700">
                    {summary.latestTest ? formatShortDate(summary.latestTest.testDate) : '—'}
                  </span>
                </p>
                {summary.partialData ? (
                  <p className="text-xs text-amber-600">
                    Some parent metrics are temporarily unavailable.
                  </p>
                ) : null}
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
