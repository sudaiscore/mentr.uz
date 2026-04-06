import { apiRequest } from './client';

export interface AdminAuditLogItem {
  id: string;
  action: string;
  targetType: string | null;
  targetId: string | null;
  description: string | null;
  adminPhone: string;
  createdAt: string;
}

export interface AdminDashboard {
  totalTeachers: number;
  totalStudents: number;
  totalParents: number;
  totalGroups: number;
  activeTeachers: number;
  suspendedTeachers: number;
  recentActions: AdminAuditLogItem[];
}

export interface AdminTeacherListItem {
  id: string;
  userId: string;
  fullName: string;
  brandName: string | null;
  phone: string;
  active: boolean;
  status: 'ACTIVE' | 'SUSPENDED';
  accessSummary: string;
  studentsCount: number;
  groupsCount: number;
  createdAt: string;
}

export interface AdminTeacherPageResponse {
  content: AdminTeacherListItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface AdminTeacherDetail extends AdminTeacherListItem {
  updatedAt: string;
  recentAuditActions: AdminAuditLogItem[];
}

export interface CreateAdminTeacherPayload {
  fullName: string;
  brandName?: string;
  phone: string;
  password: string;
}

export function getAdminDashboard(): Promise<AdminDashboard> {
  return apiRequest<AdminDashboard>('/api/v1/admin/dashboard');
}

export function listAdminTeachers(params?: {
  search?: string;
  page?: number;
  size?: number;
}): Promise<AdminTeacherPageResponse> {
  const q = new URLSearchParams();
  if (params?.search) q.set('search', params.search);
  if (params?.page != null) q.set('page', String(params.page));
  if (params?.size != null) q.set('size', String(params.size));
  return apiRequest<AdminTeacherPageResponse>(`/api/v1/admin/teachers?${q}`);
}

export function getAdminTeacher(id: string): Promise<AdminTeacherDetail> {
  return apiRequest<AdminTeacherDetail>(`/api/v1/admin/teachers/${id}`);
}

export function createAdminTeacher(payload: CreateAdminTeacherPayload): Promise<AdminTeacherDetail> {
  return apiRequest<AdminTeacherDetail>('/api/v1/admin/teachers', {
    method: 'POST',
    body: payload,
  });
}

export function activateAdminTeacher(id: string): Promise<AdminTeacherDetail> {
  return apiRequest<AdminTeacherDetail>(`/api/v1/admin/teachers/${id}/activate`, {
    method: 'POST',
  });
}

export function suspendAdminTeacher(id: string): Promise<AdminTeacherDetail> {
  return apiRequest<AdminTeacherDetail>(`/api/v1/admin/teachers/${id}/suspend`, {
    method: 'POST',
  });
}
