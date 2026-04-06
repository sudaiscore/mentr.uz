import { apiRequest } from './client';

// ─── Types ────────────────────────────────────────────────────────────────────

export type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'LATE' | 'EXCUSED';

export interface AttendanceItem {
  id: string | null; // null = not yet marked
  studentId: string;
  firstName: string;
  lastName: string;
  fullName: string;
  status: AttendanceStatus | null;
  notes: string | null;
  markedAt: string | null;
}

export interface LessonAttendanceData {
  lessonId: string;
  lessonDate: string;
  startDatetime: string;
  groupId: string;
  groupName: string;
  totalStudents: number;
  markedCount: number;
  students: AttendanceItem[];
}

export interface MarkAttendanceBulkPayload {
  items: {
    studentId: string;
    status: AttendanceStatus;
    notes?: string;
  }[];
}

// ─── API calls ────────────────────────────────────────────────────────────────

export function getLessonAttendance(lessonId: string): Promise<LessonAttendanceData> {
  return apiRequest<LessonAttendanceData>(`/api/v1/attendance/lesson/${lessonId}`);
}

export function bulkMarkAttendance(
  lessonId: string,
  payload: MarkAttendanceBulkPayload,
): Promise<AttendanceItem[]> {
  return apiRequest<AttendanceItem[]>(`/api/v1/attendance/lesson/${lessonId}`, {
    method: 'POST',
    body: payload,
  });
}



export interface StudentAttendanceHistoryItem {
  attendanceId: string;
  lessonId: string;
  lessonDate: string; // "yyyy-MM-dd"
  startDatetime: string | null;
  groupId: string | null;
  groupName: string | null;
  status: AttendanceStatus;
  notes: string | null;
  markedAt: string | null;
}

export interface GroupAttendanceLessonRow {
  lessonId: string;
  lessonDate: string;
  startDatetime: string | null;
  lessonStatus: string;
  presentCount: number;
  absentCount: number;
  lateCount: number;
  excusedCount: number;
  notMarkedCount: number;
  totalStudents: number;
  attendancePercent: number;
}

export interface GroupAttendanceSummary {
  groupId: string;
  groupName: string;
  activeStudentCount: number;
  lessons: GroupAttendanceLessonRow[];
}

export function getStudentAttendanceHistory(
  studentId: string,
): Promise<StudentAttendanceHistoryItem[]> {
  return apiRequest<StudentAttendanceHistoryItem[]>(`/api/v1/attendance/student/${studentId}`);
}

export function getGroupAttendanceSummary(
  groupId: string,
): Promise<GroupAttendanceSummary> {
  return apiRequest<GroupAttendanceSummary>(`/api/v1/attendance/group/${groupId}`);
}
