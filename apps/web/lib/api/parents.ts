import { apiRequest } from './client';

export interface ParentProfileData {
  id: string;
  userId?: string;
  fullName: string;
  phone?: string;
  createdAt?: string;
}

export interface ParentChild {
  id: string;
  firstName: string;
  lastName: string;
  fullName: string;
  phone: string | null;
  status?: string;
  createdAt?: string;
  updatedAt?: string;
  notes?: string | null;
  hasUserAccount?: boolean;
}

export function getParentProfile(): Promise<ParentProfileData> {
  return apiRequest<ParentProfileData>('/api/v1/parents/me');
}

export function listParentChildren(): Promise<ParentChild[]> {
  return apiRequest<ParentChild[]>('/api/v1/parents/me/children');
}
