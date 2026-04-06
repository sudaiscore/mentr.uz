import { apiRequest } from './client';

// ─── Types ────────────────────────────────────────────────────────────────────

export type HomeworkStatus = 'ASSIGNED' | 'SUBMITTED' | 'REVIEWED' | 'RETURNED';

export interface HomeworkSubmission {
  id: string;
  studentId: string;
  studentFirstName: string;
  studentLastName: string;
  status: HomeworkStatus;
  score: number | null;
  teacherComment: string | null;
  submittedAt: string | null;
  reviewedAt: string | null;
  fileIds: string[];
}

export interface HomeworkListItem {
  id: string;
  title: string;
  groupId: string | null;
  groupName: string | null;
  studentId: string | null;
  studentFullName: string | null;
  lessonId: string | null;
  assignedDate: string; // "yyyy-MM-dd"
  submissionCount: number;
  createdAt: string;
}

export interface HomeworkDetail extends HomeworkListItem {
  description: string | null;
  updatedAt: string;
  attachmentFileIds: string[];
  submissions: HomeworkSubmission[];
}

export interface HomeworkPageResponse {
  content: HomeworkListItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface CreateHomeworkPayload {
  title: string;
  description?: string;
  groupId?: string;
  studentId?: string;
  lessonId?: string;
  assignedDate?: string;
  attachmentFileIds?: string[];
}

export interface ReviewSubmissionPayload {
  /** Must be REVIEWED or RETURNED */
  status: 'REVIEWED' | 'RETURNED';
  score?: number;
  teacherComment?: string;
}

export interface SubmitHomeworkPayload {
  fileIds?: string[];
}

// ─── API calls ────────────────────────────────────────────────────────────────

export function listHomework(params?: {
  groupId?: string;
  studentId?: string;
  page?: number;
  size?: number;
}): Promise<HomeworkPageResponse> {
  const q = new URLSearchParams();
  if (params?.groupId)   q.set('groupId',   params.groupId);
  if (params?.studentId) q.set('studentId', params.studentId);
  if (params?.page != null) q.set('page', String(params.page));
  if (params?.size != null) q.set('size', String(params.size));
  return apiRequest<HomeworkPageResponse>(`/api/v1/homework?${q}`);
}

export function getHomework(id: string): Promise<HomeworkDetail> {
  return apiRequest<HomeworkDetail>(`/api/v1/homework/${id}`);
}

export function createHomework(payload: CreateHomeworkPayload): Promise<HomeworkDetail> {
  return apiRequest<HomeworkDetail>('/api/v1/homework', {
    method: 'POST',
    body: payload,
  });
}

export function deleteHomework(id: string): Promise<void> {
  return apiRequest<void>(`/api/v1/homework/${id}`, { method: 'DELETE' });
}

export function reviewSubmission(
  submissionId: string,
  payload: ReviewSubmissionPayload,
): Promise<HomeworkSubmission> {
  return apiRequest<HomeworkSubmission>(
    `/api/v1/homework/submissions/${submissionId}/review`,
    { method: 'PATCH', body: payload },
  );
}

export function submitHomework(
  homeworkId: string,
  payload: SubmitHomeworkPayload = {},
): Promise<HomeworkSubmission> {
  return apiRequest<HomeworkSubmission>(`/api/v1/homework/${homeworkId}/submissions`, {
    method: 'POST',
    body: payload,
  });
}
