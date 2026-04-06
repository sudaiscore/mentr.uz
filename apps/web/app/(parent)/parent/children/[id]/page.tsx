'use client';

import Link from 'next/link';
import { useParams } from 'next/navigation';
import { useEffect, useState } from 'react';
import {
  getStudentAttendanceHistory,
  type StudentAttendanceHistoryItem,
} from '@/lib/api/attendance';
import { ApiError } from '@/lib/api/client';
import {
  getHomework,
  listHomework,
  type HomeworkStatus,
} from '@/lib/api/homework';
import { listParentChildren, type ParentChild } from '@/lib/api/parents';
import { getStudent, type StudentDetail } from '@/lib/api/students';
import { getTest, listTests } from '@/lib/api/tests';

type DerivedHomeworkItem = {
  id: string;
  title: string;
  assignedDate: string;
  status: HomeworkStatus;
};

type DerivedTestItem = {
  id: string;
  title: string;
  testDate: string;
  scoreLabel: string;
  rankLabel: string | null;
};

type SectionErrors = {
  student?: string;
  attendance?: string;
  homework?: string;
  tests?: string;
};

function getTimeValue(value?: string | null) {
  if (!value) return 0;
  const normalized = value.includes('T') ? value : `${value}T00:00:00`;
  return new Date(normalized).getTime();
}

function formatDate(value?: string | null) {
  if (!value) return '—';
  const date = value.includes('T') ? new Date(value) : new Date(`${value}T00:00:00`);
  return date.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

function formatDateTime(value?: string | null) {
  if (!value) return '—';
  return new Date(value).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

function computeAttendanceRate(history: StudentAttendanceHistoryItem[]) {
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

function AttendanceStatusPill({ status }: { status: string }) {
  const tone =
    status === 'PRESENT'
      ? 'bg-emerald-50 text-emerald-700'
      : status === 'LATE'
        ? 'bg-amber-50 text-amber-700'
        : status === 'EXCUSED'
          ? 'bg-sky-50 text-sky-700'
          : 'bg-rose-50 text-rose-700';

  return (
    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${tone}`}>
      {status}
    </span>
  );
}

function HomeworkStatusPill({ status }: { status: HomeworkStatus }) {
  const tone =
    status === 'REVIEWED'
      ? 'bg-emerald-50 text-emerald-700'
      : status === 'SUBMITTED'
        ? 'bg-amber-50 text-amber-700'
        : status === 'RETURNED'
          ? 'bg-rose-50 text-rose-700'
          : 'bg-slate-100 text-slate-700';

  return (
    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${tone}`}>
      {status}
    </span>
  );
}

function MetricCard({
  label,
  value,
  helper,
}: {
  label: string;
  value: string;
  helper: string;
}) {
  return (
    <div className="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
      <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">{label}</p>
      <p className="mt-3 text-2xl font-semibold text-gray-900">{value}</p>
      <p className="mt-2 text-xs text-gray-500">{helper}</p>
    </div>
  );
}

function SectionCard({
  title,
  description,
  error,
  children,
}: {
  title: string;
  description: string;
  error?: string;
  children: React.ReactNode;
}) {
  return (
    <section className="rounded-3xl border border-gray-100 bg-white p-5 shadow-sm">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h3 className="text-lg font-semibold text-gray-900">{title}</h3>
          <p className="mt-1 text-sm text-gray-500">{description}</p>
        </div>
        {error ? <p className="text-xs text-amber-600">{error}</p> : null}
      </div>
      <div className="mt-5">{children}</div>
    </section>
  );
}

async function buildHomeworkItems(studentId: string) {
  const page = await listHomework({ studentId, page: 0, size: 20 });
  const sortedHomework = [...page.content].sort(
    (a, b) => getTimeValue(b.assignedDate) - getTimeValue(a.assignedDate),
  );
  const detailResults = await Promise.allSettled(sortedHomework.map((item) => getHomework(item.id)));

  const homeworkItems: DerivedHomeworkItem[] = sortedHomework.map((item, index) => {
    const detail = detailResults[index];
    const studentSubmission =
      detail?.status === 'fulfilled'
        ? detail.value.submissions.find((submission) => submission.studentId === studentId) ?? null
        : null;

    return {
      id: item.id,
      title: item.title,
      assignedDate: item.assignedDate,
      status: studentSubmission?.status ?? 'ASSIGNED',
    };
  });

  return {
    total: page.totalElements,
    items: homeworkItems,
    partialData: detailResults.some((item) => item.status === 'rejected'),
  };
}

async function buildTestItems(studentId: string) {
  const page = await listTests({ studentId, page: 0, size: 20 });
  const sortedTests = [...page.content].sort(
    (a, b) => getTimeValue(b.testDate) - getTimeValue(a.testDate),
  );
  const detailResults = await Promise.allSettled(sortedTests.map((item) => getTest(item.id)));

  const tests: DerivedTestItem[] = sortedTests.map((item, index) => {
    const detail = detailResults[index];
    const result =
      detail?.status === 'fulfilled'
        ? detail.value.results.find((entry) => entry.studentId === studentId) ?? null
        : null;

    return {
      id: item.id,
      title: item.title,
      testDate: item.testDate,
      scoreLabel: result ? formatTestScoreLabel(result) : 'Pending',
      rankLabel: result?.rankInGroup != null ? `#${result.rankInGroup}` : null,
    };
  });

  return {
    items: tests,
    partialData: detailResults.some((item) => item.status === 'rejected'),
  };
}

export default function ParentChildDetailPage() {
  const params = useParams<{ id: string }>();
  const childId = Array.isArray(params.id) ? params.id[0] : params.id;

  const [linkedChild, setLinkedChild] = useState<ParentChild | null>(null);
  const [student, setStudent] = useState<StudentDetail | null>(null);
  const [attendance, setAttendance] = useState<StudentAttendanceHistoryItem[]>([]);
  const [homeworkItems, setHomeworkItems] = useState<DerivedHomeworkItem[]>([]);
  const [homeworkTotal, setHomeworkTotal] = useState<number | null>(null);
  const [testItems, setTestItems] = useState<DerivedTestItem[]>([]);
  const [sectionErrors, setSectionErrors] = useState<SectionErrors>({});
  const [partialHomeworkData, setPartialHomeworkData] = useState(false);
  const [partialTestData, setPartialTestData] = useState(false);
  const [loading, setLoading] = useState(true);
  const [accessDenied, setAccessDenied] = useState(false);
  const [pageError, setPageError] = useState('');

  useEffect(() => {
    let cancelled = false;

    async function loadChild() {
      if (!childId) return;

      setLoading(true);
      setAccessDenied(false);
      setPageError('');
      setSectionErrors({});
      setPartialHomeworkData(false);
      setPartialTestData(false);

      try {
        const children = await listParentChildren();
        const child = children.find((item) => item.id === childId) ?? null;

        if (!child) {
          if (!cancelled) {
            setAccessDenied(true);
            setLinkedChild(null);
          }
          return;
        }

        if (!cancelled) {
          setLinkedChild(child);
        }

        const [studentResult, attendanceResult, homeworkResult, testsResult] =
          await Promise.allSettled([
            getStudent(childId),
            getStudentAttendanceHistory(childId),
            buildHomeworkItems(childId),
            buildTestItems(childId),
          ]);

        if (cancelled) return;

        const nextErrors: SectionErrors = {};

        if (studentResult.status === 'fulfilled') {
          setStudent(studentResult.value);
        } else {
          nextErrors.student =
            studentResult.reason instanceof ApiError
              ? studentResult.reason.message
              : 'Student details are unavailable right now.';
          setStudent(null);
        }

        if (attendanceResult.status === 'fulfilled') {
          setAttendance(
            [...attendanceResult.value].sort(
              (a, b) =>
                getTimeValue(b.startDatetime ?? b.lessonDate) -
                getTimeValue(a.startDatetime ?? a.lessonDate),
            ),
          );
        } else {
          nextErrors.attendance =
            attendanceResult.reason instanceof ApiError
              ? attendanceResult.reason.message
              : 'Attendance history is unavailable right now.';
          setAttendance([]);
        }

        if (homeworkResult.status === 'fulfilled') {
          setHomeworkItems(homeworkResult.value.items);
          setHomeworkTotal(homeworkResult.value.total);
          setPartialHomeworkData(homeworkResult.value.partialData);
        } else {
          nextErrors.homework =
            homeworkResult.reason instanceof ApiError
              ? homeworkResult.reason.message
              : 'Homework data is unavailable right now.';
          setHomeworkItems([]);
          setHomeworkTotal(null);
        }

        if (testsResult.status === 'fulfilled') {
          setTestItems(testsResult.value.items);
          setPartialTestData(testsResult.value.partialData);
        } else {
          nextErrors.tests =
            testsResult.reason instanceof ApiError
              ? testsResult.reason.message
              : 'Test data is unavailable right now.';
          setTestItems([]);
        }

        setSectionErrors(nextErrors);
      } catch (err) {
        if (!cancelled) {
          setPageError(
            err instanceof ApiError
              ? err.message
              : 'Could not load this child right now.',
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadChild();

    return () => {
      cancelled = true;
    };
  }, [childId]);

  const attendanceRate = computeAttendanceRate(attendance);
  const latestTest = testItems[0] ?? null;
  const displayName = student?.fullName ?? linkedChild?.fullName ?? 'Child';

  if (loading) {
    return (
      <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
        Loading child details…
      </div>
    );
  }

  if (pageError) {
    return (
      <div className="space-y-4">
        <Link href="/parent/children" className="text-sm font-medium text-emerald-700 hover:underline">
          ← Back to children
        </Link>
        <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {pageError}
        </div>
      </div>
    );
  }

  if (accessDenied) {
    return (
      <div className="space-y-4">
        <Link href="/parent/children" className="text-sm font-medium text-emerald-700 hover:underline">
          ← Back to children
        </Link>
        <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center shadow-sm">
          <p className="text-3xl">🔒</p>
          <h2 className="mt-3 text-lg font-semibold text-gray-900">Child not available</h2>
          <p className="mt-2 text-sm text-gray-500">
            This student is not linked to your parent account.
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <Link href="/parent/children" className="inline-flex text-sm font-medium text-emerald-700 hover:underline">
        ← Back to children
      </Link>

      <section className="rounded-3xl border border-gray-100 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.2em] text-emerald-600">
              Student Profile
            </p>
            <h2 className="mt-1 text-2xl font-semibold text-gray-900">{displayName}</h2>
            <p className="mt-1 text-sm text-gray-500">
              {student?.phone ?? linkedChild?.phone ?? 'No phone number'}
            </p>
          </div>
          <div className="rounded-2xl bg-emerald-50 px-4 py-3 text-right">
            <p className="text-xs font-semibold uppercase tracking-[0.18em] text-emerald-600">
              Latest Test
            </p>
            <p className="mt-2 text-lg font-semibold text-emerald-900">
              {latestTest?.scoreLabel ?? '—'}
            </p>
            <p className="text-xs text-emerald-700">
              {latestTest
                ? `${latestTest.title}${latestTest.rankLabel ? ` · ${latestTest.rankLabel}` : ''}`
                : 'No recorded tests yet'}
            </p>
          </div>
        </div>

        <div className="mt-6 grid gap-4 md:grid-cols-4">
          <MetricCard
            label="Attendance"
            value={attendanceRate != null ? `${attendanceRate}%` : '—'}
            helper="Rate across marked attendance records"
          />
          <MetricCard
            label="Homework"
            value={homeworkTotal != null ? String(homeworkTotal) : '—'}
            helper="Assignments currently returned by the API"
          />
          <MetricCard
            label="Status"
            value={student?.status ?? linkedChild?.status ?? '—'}
            helper="Student profile status"
          />
          <MetricCard
            label="Account"
            value={student?.hasUserAccount || linkedChild?.hasUserAccount ? 'Linked' : 'Profile only'}
            helper="Whether the student has a separate login"
          />
        </div>

        {sectionErrors.student ? (
          <p className="mt-4 text-sm text-amber-600">{sectionErrors.student}</p>
        ) : null}
      </section>

      <SectionCard
        title="Attendance History"
        description="Recent attendance marks for this child."
        error={sectionErrors.attendance}
      >
        {attendance.length === 0 ? (
          <p className="text-sm text-gray-500">No attendance history is available yet.</p>
        ) : (
          <div className="space-y-3">
            {attendance.map((item) => (
              <div
                key={item.attendanceId}
                className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-gray-100 px-4 py-3"
              >
                <div>
                  <p className="text-sm font-medium text-gray-900">
                    {formatDate(item.lessonDate)}
                  </p>
                  <p className="text-xs text-gray-500">
                    {item.groupName || 'Group not available'}
                    {item.startDatetime ? ` · ${formatDateTime(item.startDatetime)}` : ''}
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  {item.notes ? <p className="text-xs text-gray-500">{item.notes}</p> : null}
                  <AttendanceStatusPill status={item.status} />
                </div>
              </div>
            ))}
          </div>
        )}
      </SectionCard>

      <SectionCard
        title="Homework"
        description="Assignments connected to this child."
        error={
          sectionErrors.homework ||
          (partialHomeworkData ? 'Some homework statuses could not be resolved.' : undefined)
        }
      >
        {homeworkItems.length === 0 ? (
          <p className="text-sm text-gray-500">No homework is visible yet.</p>
        ) : (
          <div className="space-y-3">
            {homeworkItems.map((item) => (
              <div
                key={item.id}
                className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-gray-100 px-4 py-3"
              >
                <div>
                  <p className="text-sm font-medium text-gray-900">{item.title}</p>
                  <p className="text-xs text-gray-500">
                    Assigned {formatDate(item.assignedDate)}
                  </p>
                </div>
                <HomeworkStatusPill status={item.status} />
              </div>
            ))}
          </div>
        )}
      </SectionCard>

      <SectionCard
        title="Test Results"
        description="Simple test outcomes and ranking when available."
        error={
          sectionErrors.tests ||
          (partialTestData ? 'Some test results could not be resolved.' : undefined)
        }
      >
        {testItems.length === 0 ? (
          <p className="text-sm text-gray-500">No test results are visible yet.</p>
        ) : (
          <div className="space-y-3">
            {testItems.map((item) => (
              <div
                key={item.id}
                className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-gray-100 px-4 py-3"
              >
                <div>
                  <p className="text-sm font-medium text-gray-900">{item.title}</p>
                  <p className="text-xs text-gray-500">{formatDate(item.testDate)}</p>
                </div>
                <div className="text-right">
                  <p className="text-sm font-semibold text-gray-900">{item.scoreLabel}</p>
                  <p className="text-xs text-gray-500">{item.rankLabel ?? 'No rank'}</p>
                </div>
              </div>
            ))}
          </div>
        )}
      </SectionCard>
    </div>
  );
}
