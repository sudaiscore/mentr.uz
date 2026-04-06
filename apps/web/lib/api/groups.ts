import { apiRequest } from './client';

// ─── Types ────────────────────────────────────────────────────────────────────

export type GroupStatus = 'ACTIVE' | 'ARCHIVED';
export type PaymentDueType = 'BEGINNING_OF_MONTH' | 'END_OF_MONTH' | 'PER_LESSON';

export interface GroupSchedule {
  id: string;
  weekday: number;       // 1=Monday … 7=Sunday
  weekdayName: string;   // e.g. "Monday"
  startTime: string;     // "HH:mm"
  endTime: string;
  active: boolean;
}

export interface GroupListItem {
  id: string;
  name: string;
  status: GroupStatus;
  monthlyFee: number;
  paymentDueType: PaymentDueType;
  lessonDurationMinutes: number;
  activeStudentCount: number;
  createdAt: string;
}

export interface GroupPageResponse {
  content: GroupListItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface GroupDetail extends GroupListItem {
  notes: string | null;
  schedules: GroupSchedule[];
  /** Backend field is activeStudents (GroupDetailResponse.activeStudents) */
  activeStudents: GroupStudentItem[];
  updatedAt: string;
}

export interface GroupStudentItem {
  membershipId: string;
  studentId: string;
  firstName: string;
  lastName: string;
  fullName: string;
  /** Effective fee: customMonthlyFee if set, otherwise group.monthlyFee */
  effectiveMonthlyFee: number;
  customMonthlyFee: number | null;
  joinedAt: string;
  status: string;
}

export interface SchedulePayload {
  weekday: number;
  startTime: string; // "HH:mm"
  endTime: string;
}

export interface CreateGroupPayload {
  name: string;
  monthlyFee: number;
  paymentDueType: PaymentDueType;
  lessonDurationMinutes?: number;
  notes?: string;
  schedules: SchedulePayload[];
}

// ─── API calls ────────────────────────────────────────────────────────────────

export function listGroups(params?: {
  search?: string;
  status?: GroupStatus;
  page?: number;
  size?: number;
}): Promise<GroupPageResponse> {
  const q = new URLSearchParams();
  if (params?.search) q.set('search', params.search);
  if (params?.status) q.set('status', params.status);
  if (params?.page != null) q.set('page', String(params.page));
  if (params?.size != null) q.set('size', String(params.size));
  return apiRequest<GroupPageResponse>(`/api/v1/groups?${q}`);
}

export function createGroup(payload: CreateGroupPayload): Promise<GroupDetail> {
  return apiRequest<GroupDetail>('/api/v1/groups', {
    method: 'POST',
    body: payload,
  });
}

export function getGroup(id: string): Promise<GroupDetail> {
  return apiRequest<GroupDetail>(`/api/v1/groups/${id}`);
}

export function addStudentToGroup(
  groupId: string,
  studentId: string,
  customMonthlyFee?: number,
): Promise<GroupStudentItem> {
  return apiRequest<GroupStudentItem>(`/api/v1/groups/${groupId}/students`, {
    method: 'POST',
    body: { studentId, ...(customMonthlyFee ? { customMonthlyFee } : {}) },
  });
}

export function removeStudentFromGroup(
  groupId: string,
  studentId: string,
): Promise<void> {
  return apiRequest<void>(`/api/v1/groups/${groupId}/students/${studentId}`, {
    method: 'DELETE',
  });
}
