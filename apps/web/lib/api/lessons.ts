import { apiRequest } from './client';

// ─── Types ────────────────────────────────────────────────────────────────────

export type LessonStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED' | 'RESCHEDULED';

export interface LessonCalendarItem {
  id: string;
  groupId: string | null;
  groupName: string | null;
  lessonDate: string; // "yyyy-MM-dd"
  weekday: number;
  startDatetime: string; // ISO instant
  endDatetime: string;
  status: LessonStatus;
  isHoliday: boolean;
}

export interface LessonPageItem {
  id: string;
  groupId: string | null;
  groupName: string | null;
  lessonDate: string;
  startDatetime: string;
  endDatetime: string;
  status: LessonStatus;
}

export interface LessonPageResponse {
  content: LessonPageItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface GenerateLessonsPayload {
  groupId: string;
  fromDate: string; // "yyyy-MM-dd"
  toDate: string;
}

export interface GenerateLessonsResult {
  generatedCount: number;
  skippedCount: number;
  groupId: string;
  fromDate: string;
  toDate: string;
}

// ─── API calls ────────────────────────────────────────────────────────────────

export function getLessonCalendar(params: {
  from: string;
  to: string;
  groupId?: string;
}): Promise<LessonCalendarItem[]> {
  const q = new URLSearchParams({ from: params.from, to: params.to });
  if (params.groupId) q.set('groupId', params.groupId);
  return apiRequest<LessonCalendarItem[]>(`/api/v1/lessons/calendar?${q}`);
}

export function getLessonsForGroup(
  groupId: string,
  params?: { from?: string; to?: string; page?: number; size?: number },
): Promise<LessonPageResponse> {
  const q = new URLSearchParams({ groupId });
  if (params?.from)  q.set('from', params.from);
  if (params?.to)    q.set('to', params.to);
  if (params?.page != null) q.set('page', String(params.page));
  if (params?.size != null) q.set('size', String(params.size));
  return apiRequest<LessonPageResponse>(`/api/v1/lessons?${q}`);
}

export function generateLessons(
  payload: GenerateLessonsPayload,
): Promise<GenerateLessonsResult> {
  return apiRequest<GenerateLessonsResult>('/api/v1/lessons/generate', {
    method: 'POST',
    body: payload,
  });
}
