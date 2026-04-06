import { apiRequest } from './client';

// ─── Types ────────────────────────────────────────────────────────────────────

export type StudentStatus = 'ACTIVE' | 'INACTIVE';

export interface StudentListItem {
  id: string;
  firstName: string;
  lastName: string;
  fullName: string;
  phone: string | null;
  status: StudentStatus;
  createdAt: string;
}

export interface StudentPageResponse {
  content: StudentListItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface StudentDetail extends StudentListItem {
  notes: string | null;
  teacherId?: string;
  updatedAt: string;
  /** True if this student has a linked platform account. */
  hasUserAccount: boolean;
}

export interface CreateStudentPayload {
  firstName: string;
  lastName: string;
  phone?: string;
  notes?: string;
}

// ─── API calls ────────────────────────────────────────────────────────────────

export function listStudents(params: {
  search?: string;
  status?: StudentStatus;
  page?: number;
  size?: number;
}): Promise<StudentPageResponse> {
  const q = new URLSearchParams();
  if (params.search)  q.set('search', params.search);
  if (params.status)  q.set('status', params.status);
  if (params.page  != null) q.set('page', String(params.page));
  if (params.size  != null) q.set('size', String(params.size));
  return apiRequest<StudentPageResponse>(`/api/v1/students?${q}`);
}

export function createStudent(payload: CreateStudentPayload): Promise<StudentDetail> {
  return apiRequest<StudentDetail>('/api/v1/students', {
    method: 'POST',
    body: payload,
  });
}

export function getStudent(id: string): Promise<StudentDetail> {
  return apiRequest<StudentDetail>(`/api/v1/students/${id}`);
}

export function updateStudent(
  id: string,
  payload: Partial<CreateStudentPayload & { status: StudentStatus }>,
): Promise<StudentDetail> {
  return apiRequest<StudentDetail>(`/api/v1/students/${id}`, {
    method: 'PATCH',
    body: payload,
  });
}
