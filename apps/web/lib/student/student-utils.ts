import type { StudentAttendanceHistoryItem } from '@/lib/api/attendance';
import type { MeData } from '@/lib/auth/auth-client';

export function getStudentProfileId(user: MeData | null): string | null {
  if (!user || user.role.toUpperCase() !== 'STUDENT') return null;
  return user.profile?.profileId ?? null;
}

export function getStudentDisplayName(user: MeData | null): string {
  return user?.profile?.fullName ?? user?.phone ?? 'Student';
}

export function getTimeValue(value?: string | null): number {
  if (!value) return 0;
  const normalized = value.includes('T') ? value : `${value}T00:00:00`;
  return new Date(normalized).getTime();
}

export function formatShortDate(value?: string | null): string {
  if (!value) return '-';
  const normalized = value.includes('T') ? value : `${value}T00:00:00`;
  return new Date(normalized).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '-';
  return new Date(value).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function computeAttendanceRate(
  history: StudentAttendanceHistoryItem[],
): number | null {
  if (history.length === 0) return null;

  const attended = history.filter(
    (item) => item.status === 'PRESENT' || item.status === 'LATE',
  ).length;

  return Math.round((attended / history.length) * 100);
}

export function formatTestScoreLabel(result: {
  score: number | null;
  percentValue: number | null;
}): string {
  if (result.percentValue != null) return `${result.percentValue}%`;
  if (result.score != null) return `${result.score}`;
  return 'Recorded';
}
