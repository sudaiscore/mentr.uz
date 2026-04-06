import { apiRequest } from './client';

export interface TeacherProfileData {
  id: string;
  userId: string;
  fullName: string;
  phone?: string;
  email?: string;
  bio?: string;
  timezone?: string;
  createdAt: string;
}

export function getTeacherProfile(): Promise<TeacherProfileData> {
  return apiRequest<TeacherProfileData>('/api/v1/teachers/me');
}
