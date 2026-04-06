import { apiRequest } from './client';

export type NotificationEventType =
  | 'lesson_reminder'
  | 'lesson_cancelled'
  | 'homework_assigned'
  | 'test_result_published'
  | 'attendance_absent'
  | 'attendance_streak_absent'
  | 'system';

export interface NotificationItem {
  id: string;
  eventType: NotificationEventType;
  title: string;
  body: string;
  relatedEntityType: string | null;
  relatedEntityId: string | null;
  channel: string;
  read: boolean;
  readAt: string | null;
  scheduledFor: string | null;
  sentAt: string | null;
  createdAt: string;
}

export interface NotificationPageResponse {
  content: NotificationItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export type NotificationTargetRole = 'PARENT' | 'STUDENT';

export interface NotificationPreference {
  id: string;
  targetRole: NotificationTargetRole;
  eventType: NotificationEventType;
  viaInApp: boolean;
  viaTelegram: boolean;
  enabled: boolean;
  groupId: string | null;
  studentId: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface UpdateNotificationPreferenceItem {
  targetRole: NotificationTargetRole;
  eventType: NotificationEventType;
  viaInApp?: boolean;
  viaTelegram?: boolean;
  isEnabled?: boolean;
  groupId?: string | null;
  studentId?: string | null;
}

export function listNotifications(params?: {
  unread?: boolean;
  eventType?: NotificationEventType;
  page?: number;
  size?: number;
}): Promise<NotificationPageResponse> {
  const query = new URLSearchParams();
  if (params?.unread != null) query.set('unread', String(params.unread));
  if (params?.eventType) query.set('eventType', params.eventType);
  if (params?.page != null) query.set('page', String(params.page));
  if (params?.size != null) query.set('size', String(params.size));
  const suffix = query.toString();
  return apiRequest<NotificationPageResponse>(
    `/api/v1/notifications${suffix ? `?${suffix}` : ''}`,
  );
}

export function markNotificationRead(id: string): Promise<NotificationItem> {
  return apiRequest<NotificationItem>(`/api/v1/notifications/${id}/read`, {
    method: 'PATCH',
  });
}

export function markAllNotificationsRead(): Promise<void> {
  return apiRequest<void>('/api/v1/notifications/read-all', {
    method: 'PATCH',
  });
}

export function listNotificationPreferences(): Promise<NotificationPreference[]> {
  return apiRequest<NotificationPreference[]>('/api/v1/notifications/preferences');
}

export function updateNotificationPreferences(
  preferences: UpdateNotificationPreferenceItem[],
): Promise<NotificationPreference[]> {
  return apiRequest<NotificationPreference[]>('/api/v1/notifications/preferences', {
    method: 'PATCH',
    body: { preferences },
  });
}
