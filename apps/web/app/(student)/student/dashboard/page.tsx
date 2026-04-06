'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import {
  getStudentAttendanceHistory,
  type StudentAttendanceHistoryItem,
} from '@/lib/api/attendance';
import { ApiError } from '@/lib/api/client';
import { getStudent, type StudentDetail } from '@/lib/api/students';
import { useAuth } from '@/lib/auth/use-auth';
import {
  loadStudentHomework,
  loadStudentTests,
  type StudentHomeworkItem,
  type StudentTestItem,
} from '@/lib/student/student-data';
import {
  computeAttendanceRate,
  formatDateTime,
  formatShortDate,
  getStudentDisplayName,
  getStudentProfileId,
} from '@/lib/student/student-utils';

type SectionErrors = {
  student?: string;
  attendance?: string;
  homework?: string;
  tests?: string;
};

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

function HomeworkStatusPill({ status }: { status: StudentHomeworkItem['status'] }) {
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

function SummaryCard({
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
      <p className="text-xs font-semibold uppercase tracking-[0.18em] text-gray-400">
        {label}
      </p>
      <p className="mt-3 text-2xl font-semibold text-gray-900">{value}</p>
      <p className="mt-2 text-xs text-gray-500">{helper}</p>
    </div>
  );
}

function QuickLinkCard({
  href,
  title,
  description,
}: {
  href: string;
  title: string;
  description: string;
}) {
  return (
    <Link
      href={href}
      className="rounded-2xl border border-gray-100 bg-white p-4 shadow-sm transition-colors hover:border-amber-200 hover:bg-amber-50/50"
    >
      <p className="text-sm font-semibold text-gray-900">{title}</p>
      <p className="mt-2 text-sm text-gray-500">{description}</p>
    </Link>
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

export default function StudentDashboardPage() {
  const { user } = useAuth();
  const studentId = getStudentProfileId(user);

  const [student, setStudent] = useState<StudentDetail | null>(null);
  const [attendanceHistory, setAttendanceHistory] = useState<StudentAttendanceHistoryItem[]>([]);
  const [homeworkItems, setHomeworkItems] = useState<StudentHomeworkItem[]>([]);
  const [homeworkTotal, setHomeworkTotal] = useState<number | null>(null);
  const [testItems, setTestItems] = useState<StudentTestItem[]>([]);
  const [sectionErrors, setSectionErrors] = useState<SectionErrors>({});
  const [partialHomeworkData, setPartialHomeworkData] = useState(false);
  const [partialTestData, setPartialTestData] = useState(false);
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState('');

  useEffect(() => {
    let cancelled = false;

    async function loadDashboard() {
      if (!studentId) {
        setLoading(false);
        setPageError('Your student profile is not linked yet.');
        return;
      }

      setLoading(true);
      setPageError('');
      setSectionErrors({});
      setPartialHomeworkData(false);
      setPartialTestData(false);

      const [studentResult, attendanceResult, homeworkResult, testsResult] =
        await Promise.allSettled([
          getStudent(studentId),
          getStudentAttendanceHistory(studentId),
          loadStudentHomework(studentId, 6),
          loadStudentTests(studentId, 6),
        ]);

      if (cancelled) return;

      const nextErrors: SectionErrors = {};

      if (studentResult.status === 'fulfilled') {
        setStudent(studentResult.value);
      } else {
        nextErrors.student =
          studentResult.reason instanceof ApiError
            ? studentResult.reason.message
            : 'Student summary is unavailable right now.';
        setStudent(null);
      }

      if (attendanceResult.status === 'fulfilled') {
        setAttendanceHistory(attendanceResult.value);
      } else {
        nextErrors.attendance =
          attendanceResult.reason instanceof ApiError
            ? attendanceResult.reason.message
            : 'Attendance history is unavailable right now.';
        setAttendanceHistory([]);
      }

      if (homeworkResult.status === 'fulfilled') {
        setHomeworkItems(homeworkResult.value.items.slice(0, 3));
        setHomeworkTotal(homeworkResult.value.total);
        setPartialHomeworkData(homeworkResult.value.partialData);
      } else {
        nextErrors.homework =
          homeworkResult.reason instanceof ApiError
            ? homeworkResult.reason.message
            : 'Homework is unavailable right now.';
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
            : 'Tests are unavailable right now.';
        setTestItems([]);
      }

      setSectionErrors(nextErrors);
      setLoading(false);
    }

    loadDashboard().catch((error) => {
      if (!cancelled) {
        setPageError(
          error instanceof ApiError
            ? error.message
            : 'Could not load your student dashboard right now.',
        );
        setLoading(false);
      }
    });

    return () => {
      cancelled = true;
    };
  }, [studentId]);

  const recentAttendance = attendanceHistory.slice(0, 4);
  const attendanceRate = computeAttendanceRate(attendanceHistory);
  const latestTest = testItems[0] ?? null;
  const displayName = student?.fullName ?? getStudentDisplayName(user);

  if (loading) {
    return (
      <div className="rounded-3xl border border-gray-100 bg-white p-10 text-center text-sm text-gray-400 shadow-sm">
        Loading your student dashboard...
      </div>
    );
  }

  if (pageError) {
    return (
      <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
        {pageError}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <section className="rounded-3xl border border-gray-100 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.2em] text-amber-600">
              Student Summary
            </p>
            <h2 className="mt-1 text-2xl font-semibold text-gray-900">{displayName}</h2>
            <p className="mt-1 text-sm text-gray-500">{student?.phone ?? user?.phone}</p>
          </div>
          <div className="rounded-2xl bg-amber-50 px-4 py-3 text-right">
            <p className="text-xs font-semibold uppercase tracking-[0.18em] text-amber-600">
              Latest Test
            </p>
            <p className="mt-2 text-lg font-semibold text-amber-900">
              {latestTest?.scoreLabel ?? '-'}
            </p>
            <p className="text-xs text-amber-700">
              {latestTest
                ? `${latestTest.title}${latestTest.rankLabel ? ` · ${latestTest.rankLabel}` : ''}`
                : 'No test result yet'}
            </p>
          </div>
        </div>

        <div className="mt-6 grid gap-4 md:grid-cols-4">
          <SummaryCard
            label="Attendance"
            value={attendanceRate != null ? `${attendanceRate}%` : '-'}
            helper="Across recorded attendance marks"
          />
          <SummaryCard
            label="Homework"
            value={homeworkTotal != null ? String(homeworkTotal) : '-'}
            helper="Assignments currently visible to you"
          />
          <SummaryCard
            label="Status"
            value={student?.status ?? 'ACTIVE'}
            helper="Student profile status"
          />
          <SummaryCard
            label="Account"
            value={student?.hasUserAccount === false ? 'Profile only' : 'Linked'}
            helper="Your student account access"
          />
        </div>

        {sectionErrors.student ? (
          <p className="mt-4 text-sm text-amber-600">{sectionErrors.student}</p>
        ) : null}
      </section>

      <div className="grid gap-4 md:grid-cols-3">
        <QuickLinkCard
          href="/student/homework"
          title="Open homework"
          description="Review assignments and submit file IDs."
        />
        <QuickLinkCard
          href="/student/tests"
          title="Open tests"
          description="See scores, teacher comments, and notes."
        />
        <QuickLinkCard
          href="/student/ranking"
          title="Open ranking"
          description="Check your recent test position when ranking exists."
        />
      </div>

      <div className="grid gap-6 xl:grid-cols-2">
        <SectionCard
          title="Recent Attendance"
          description="Your latest attendance records."
          error={sectionErrors.attendance}
        >
          {recentAttendance.length === 0 ? (
            <p className="text-sm text-gray-500">No attendance records are visible yet.</p>
          ) : (
            <div className="space-y-3">
              {recentAttendance.map((item) => (
                <div
                  key={item.attendanceId}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-gray-100 px-4 py-3"
                >
                  <div>
                    <p className="text-sm font-medium text-gray-900">
                      {formatShortDate(item.lessonDate)}
                    </p>
                    <p className="text-xs text-gray-500">
                      {item.groupName || 'Group unavailable'}
                      {item.startDatetime ? ` · ${formatDateTime(item.startDatetime)}` : ''}
                    </p>
                  </div>
                  <AttendanceStatusPill status={item.status} />
                </div>
              ))}
            </div>
          )}
        </SectionCard>

        <SectionCard
          title="Latest Homework"
          description="Recent assignments and your current status."
          error={
            sectionErrors.homework ||
            (partialHomeworkData ? 'Some homework details could not be resolved.' : undefined)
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
                      {formatShortDate(item.assignedDate)}
                      {item.groupName ? ` · ${item.groupName}` : ''}
                    </p>
                  </div>
                  <HomeworkStatusPill status={item.status} />
                </div>
              ))}
            </div>
          )}
        </SectionCard>
      </div>

      <SectionCard
        title="Latest Test Result"
        description="Your most recent test outcome with comment when available."
        error={
          sectionErrors.tests ||
          (partialTestData ? 'Some test details could not be resolved.' : undefined)
        }
      >
        {!latestTest ? (
          <p className="text-sm text-gray-500">No test results are visible yet.</p>
        ) : (
          <div className="rounded-2xl border border-gray-100 px-4 py-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-gray-900">{latestTest.title}</p>
                <p className="mt-1 text-xs text-gray-500">
                  {formatShortDate(latestTest.testDate)}
                  {latestTest.groupName ? ` · ${latestTest.groupName}` : ''}
                </p>
              </div>
              <div className="text-right">
                <p className="text-lg font-semibold text-gray-900">{latestTest.scoreLabel}</p>
                <p className="text-xs text-gray-500">{latestTest.rankLabel ?? 'No rank yet'}</p>
              </div>
            </div>

            {latestTest.teacherComment ? (
              <p className="mt-4 rounded-2xl bg-gray-50 px-4 py-3 text-sm text-gray-600">
                {latestTest.teacherComment}
              </p>
            ) : null}

            <div className="mt-4">
              <Link
                href="/student/tests"
                className="text-sm font-medium text-amber-700 hover:underline"
              >
                Review all tests
              </Link>
            </div>
          </div>
        )}
      </SectionCard>
    </div>
  );
}
