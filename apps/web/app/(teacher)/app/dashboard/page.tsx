'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useAuth } from '@/lib/auth/use-auth';
import { listStudents } from '@/lib/api/students';
import { listGroups } from '@/lib/api/groups';
import { getLessonCalendar, type LessonCalendarItem, type LessonStatus } from '@/lib/api/lessons';
import { listHomework } from '@/lib/api/homework';
import { listTests } from '@/lib/api/tests';

const STATUS_COLORS: Record<string, string> = {
  SCHEDULED:   'bg-blue-50 text-blue-700',
  COMPLETED:   'bg-green-50 text-green-700',
  CANCELLED:   'bg-red-50 text-red-600',
  RESCHEDULED: 'bg-yellow-50 text-yellow-700',
};

function fmt(iso: string) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

// ─── Stat card ───────────────────────────────────────────────────────────────

function StatCard({
  label, value, icon, href, sub,
}: { label: string; value: string | number; icon: string; href: string; sub?: string }) {
  return (
    <Link href={href}
      className="group flex flex-col rounded-xl border border-gray-100 bg-white p-5 shadow-sm hover:border-indigo-200 hover:shadow-md transition-all">
      <div className="mb-3 flex items-center justify-between">
        <span className="text-xl">{icon}</span>
        <svg className="h-4 w-4 text-gray-300 group-hover:text-indigo-400 transition-colors"
          fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
          <path strokeLinecap="round" strokeLinejoin="round" d="M9 5l7 7-7 7" />
        </svg>
      </div>
      <p className="text-2xl font-bold text-gray-900 tabular-nums">{value}</p>
      <p className="mt-0.5 text-sm text-gray-500">{label}</p>
      {sub && <p className="mt-1 text-xs text-gray-400">{sub}</p>}
    </Link>
  );
}

// ─── Action card ─────────────────────────────────────────────────────────────

function ActionCard({
  href, icon, label, desc,
}: { href: string; icon: string; label: string; desc: string }) {
  return (
    <Link href={href}
      className="flex items-start gap-3 rounded-xl border border-gray-100 bg-white px-4 py-3.5 shadow-sm hover:border-indigo-200 hover:bg-indigo-50/30 transition-all">
      <span className="mt-0.5 text-lg">{icon}</span>
      <div>
        <p className="text-sm font-medium text-gray-800">{label}</p>
        <p className="text-xs text-gray-400">{desc}</p>
      </div>
    </Link>
  );
}

// ─── Page ────────────────────────────────────────────────────────────────────

export default function DashboardPage() {
  const { user } = useAuth();

  const [studentCount,  setStudentCount]  = useState<number | null>(null);
  const [groupCount,    setGroupCount]    = useState<number | null>(null);
  const [hwCount,       setHwCount]       = useState<number | null>(null);
  const [testCount,     setTestCount]     = useState<number | null>(null);
  const [todayLessons,  setTodayLessons]  = useState<LessonCalendarItem[]>([]);
  const [loading,       setLoading]       = useState(true);

  const teacherName = user?.profile?.fullName ?? 'Teacher';
  const firstName   = teacherName.split(' ')[0];
  const today       = new Date().toISOString().slice(0, 10);

  useEffect(() => {
    Promise.allSettled([
      listStudents({ page: 0, size: 1 }),
      listGroups({ page: 0, size: 1 }),
      getLessonCalendar({ from: today, to: today }),
      listHomework({ page: 0, size: 1 }),
      listTests({ page: 0, size: 1 }),
    ]).then(([students, groups, lessons, hw, tests]) => {
      if (students.status === 'fulfilled') setStudentCount(students.value.totalElements);
      if (groups.status   === 'fulfilled') setGroupCount(groups.value.totalElements);
      if (lessons.status  === 'fulfilled') setTodayLessons(lessons.value);
      if (hw.status       === 'fulfilled') setHwCount(hw.value.totalElements);
      if (tests.status    === 'fulfilled') setTestCount(tests.value.totalElements);
      setLoading(false);
    });
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const scheduledToday = todayLessons.filter((l) => l.status === 'SCHEDULED');
  const completedToday = todayLessons.filter((l) => l.status === 'COMPLETED');

  return (
    <div className="max-w-4xl">
      {/* Header */}
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">
          Good {getGreeting()}, {firstName} 👋
        </h1>
        <p className="mt-0.5 text-sm text-gray-500">
          {new Date().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })}
          {scheduledToday.length > 0 && (
            <span className="ml-2 rounded-full bg-blue-50 px-2 py-0.5 text-xs font-medium text-blue-700">
              {scheduledToday.length} lesson{scheduledToday.length !== 1 ? 's' : ''} today
            </span>
          )}
        </p>
      </div>

      {/* Stat cards */}
      <div className="mb-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Students"     value={loading ? '…' : (studentCount ?? 0)} icon="👥" href="/app/students" sub="enrolled" />
        <StatCard label="Groups"       value={loading ? '…' : (groupCount ?? 0)}   icon="🏫" href="/app/groups"   sub="active classes" />
        <StatCard label="Homework"     value={loading ? '…' : (hwCount ?? 0)}      icon="📝" href="/app/homework" sub="assignments" />
        <StatCard label="Tests"        value={loading ? '…' : (testCount ?? 0)}    icon="🧪" href="/app/tests"    sub="created" />
      </div>

      <div className="grid gap-6 lg:grid-cols-5">
        {/* Today's schedule — wider column */}
        <div className="lg:col-span-3">
          <div className="rounded-xl border border-gray-100 bg-white shadow-sm overflow-hidden">
            <div className="flex items-center justify-between border-b border-gray-50 px-5 py-3.5">
              <h2 className="font-semibold text-gray-900 text-sm">Today&apos;s schedule</h2>
              <Link href="/app/schedule" className="text-xs text-indigo-600 hover:underline">
                Full schedule →
              </Link>
            </div>

            {loading ? (
              <div className="p-8 text-center text-sm text-gray-400">Loading…</div>
            ) : todayLessons.length === 0 ? (
              <div className="p-8 text-center">
                <p className="mb-1 text-2xl">📅</p>
                <p className="text-sm text-gray-600 font-medium">No lessons today</p>
                <p className="mt-1 text-xs text-gray-400">
                  Go to{' '}
                  <Link href="/app/schedule" className="text-indigo-600 hover:underline">Schedule</Link>
                  {' '}to generate lessons from your group schedules.
                </p>
              </div>
            ) : (
              <ul className="divide-y divide-gray-50">
                {todayLessons.map((lesson) => (
                  <li key={lesson.id} className="flex items-center gap-3 px-5 py-3.5">
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2">
                        <p className="text-sm font-medium text-gray-900 truncate">
                          {lesson.groupName
                            ? <Link href={`/app/groups/${lesson.groupId}`} className="hover:text-indigo-600 transition-colors">{lesson.groupName}</Link>
                            : 'Individual lesson'}
                        </p>
                        <span className={`shrink-0 rounded-full px-2 py-0.5 text-xs font-medium ${STATUS_COLORS[lesson.status] ?? 'bg-gray-100 text-gray-600'}`}>
                          {lesson.status}
                        </span>
                      </div>
                      <p className="text-xs text-gray-400">
                        {fmt(lesson.startDatetime)} – {fmt(lesson.endDatetime)}
                      </p>
                    </div>
                    {lesson.status === 'SCHEDULED' && (
                      <Link
                        href={`/app/attendance?lessonId=${lesson.id}`}
                        className="shrink-0 rounded-lg border border-gray-200 px-2.5 py-1 text-xs font-medium text-gray-600 hover:border-indigo-300 hover:text-indigo-700 transition-colors"
                      >
                        Mark ✅
                      </Link>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        {/* Quick actions — narrow column */}
        <div className="lg:col-span-2 space-y-3">
          <h2 className="font-semibold text-gray-900 text-sm px-1">Quick actions</h2>
          <ActionCard href="/app/students?action=create"  icon="👤" label="Add student"      desc="Enroll a new student" />
          <ActionCard href="/app/groups?action=create"    icon="🏫" label="Create group"     desc="Set up a new class" />
          <ActionCard href="/app/schedule"                icon="⚡" label="Generate lessons" desc="Create lessons from schedules" />
          <ActionCard href="/app/attendance"              icon="✅" label="Mark attendance"  desc="Record today's attendance" />
          <ActionCard href="/app/homework"                icon="📝" label="Assign homework"  desc="Create a new assignment" />
          <ActionCard href="/app/tests"                   icon="🧪" label="Create test"      desc="Set up a graded test" />
        </div>
      </div>

      {/* Summary row */}
      {!loading && (completedToday.length > 0 || scheduledToday.length > 0) && (
        <div className="mt-4 flex flex-wrap gap-2 text-xs text-gray-500">
          {scheduledToday.length > 0 && (
            <span className="rounded-full border border-blue-100 bg-blue-50 px-3 py-1 text-blue-700">
              {scheduledToday.length} upcoming today
            </span>
          )}
          {completedToday.length > 0 && (
            <span className="rounded-full border border-green-100 bg-green-50 px-3 py-1 text-green-700">
              {completedToday.length} completed today
            </span>
          )}
        </div>
      )}
    </div>
  );
}

function getGreeting() {
  const h = new Date().getHours();
  if (h < 12) return 'morning';
  if (h < 17) return 'afternoon';
  return 'evening';
}
