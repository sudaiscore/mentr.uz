import { apiRequest } from './client';

export type ConversationType =
  | 'DIRECT_TEACHER_PARENT'
  | 'DIRECT_TEACHER_STUDENT'
  | 'GROUP_CHAT'
  | 'BROADCAST';

export type MessageType = 'TEXT' | 'IMAGE' | 'FILE' | 'SYSTEM';

export type BroadcastTargetType =
  | 'all_parents'
  | 'group_parents'
  | 'selected_students';

export interface MessagePreview {
  id: string;
  senderUserId: string;
  senderDisplayName: string;
  messageType: MessageType;
  bodyPreview: string | null;
  sentAt: string;
}

export interface ConversationSummary {
  id: string;
  type: ConversationType;
  title: string;
  groupId: string | null;
  groupName: string | null;
  updatedAt: string;
  unreadCount: number;
  lastMessage: MessagePreview | null;
}

export interface ConversationPageResponse {
  content: ConversationSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface ConversationParticipant {
  id: string;
  userId: string;
  role: string;
  profileId: string | null;
  displayName: string;
  joinedAt: string;
  lastReadMessageId: string | null;
  muted: boolean;
}

export interface ConversationDetail {
  id: string;
  type: ConversationType;
  title: string;
  groupId: string | null;
  groupName: string | null;
  createdByUserId: string;
  createdAt: string;
  updatedAt: string;
  participants: ConversationParticipant[];
}

export interface MessageItem {
  id: string;
  conversationId: string;
  senderUserId: string;
  senderDisplayName: string;
  senderRole: string;
  messageType: MessageType;
  body: string | null;
  pinned: boolean;
  sentAt: string;
  editedAt: string | null;
  deletedAt: string | null;
  attachmentFileIds: string[];
}

export interface MessagePageResponse {
  content: MessageItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
  order: 'ASC' | 'DESC';
}

export interface SendMessagePayload {
  body?: string;
  messageType?: MessageType;
  attachmentFileIds?: string[];
}

export interface BroadcastPayload {
  targetType: BroadcastTargetType;
  groupId?: string;
  studentIds?: string[];
  body: string;
  attachmentFileIds?: string[];
}

export interface BroadcastResult {
  conversationId: string;
  messageId: string;
  targetType: BroadcastTargetType;
  title: string;
  recipientCount: number;
  sentAt: string;
}

export function listConversations(params?: {
  page?: number;
  size?: number;
}): Promise<ConversationPageResponse> {
  const query = new URLSearchParams();
  if (params?.page != null) query.set('page', String(params.page));
  if (params?.size != null) query.set('size', String(params.size));
  const suffix = query.toString();
  return apiRequest<ConversationPageResponse>(
    `/api/v1/messages/conversations${suffix ? `?${suffix}` : ''}`,
  );
}

export function getConversation(id: string): Promise<ConversationDetail> {
  return apiRequest<ConversationDetail>(`/api/v1/messages/conversations/${id}`);
}

export function getMessages(
  id: string,
  params?: { page?: number; size?: number },
): Promise<MessagePageResponse> {
  const query = new URLSearchParams();
  if (params?.page != null) query.set('page', String(params.page));
  if (params?.size != null) query.set('size', String(params.size));
  const suffix = query.toString();
  return apiRequest<MessagePageResponse>(
    `/api/v1/messages/conversations/${id}/messages${suffix ? `?${suffix}` : ''}`,
  );
}

export function sendMessage(
  id: string,
  payload: SendMessagePayload,
): Promise<MessageItem> {
  return apiRequest<MessageItem>(`/api/v1/messages/conversations/${id}/messages`, {
    method: 'POST',
    body: {
      body: payload.body,
      messageType: payload.messageType ?? 'TEXT',
      attachmentFileIds: payload.attachmentFileIds ?? [],
    },
  });
}

export function createDirectParentConversation(
  parentId: string,
): Promise<ConversationDetail> {
  return apiRequest<ConversationDetail>(
    `/api/v1/messages/conversations/direct/parent/${parentId}`,
    { method: 'POST' },
  );
}

export function createDirectStudentConversation(
  studentId: string,
): Promise<ConversationDetail> {
  return apiRequest<ConversationDetail>(
    `/api/v1/messages/conversations/direct/student/${studentId}`,
    { method: 'POST' },
  );
}

export function createGroupConversation(groupId: string): Promise<ConversationDetail> {
  return apiRequest<ConversationDetail>(
    `/api/v1/messages/conversations/group/${groupId}`,
    { method: 'POST' },
  );
}

export function sendBroadcast(payload: BroadcastPayload): Promise<BroadcastResult> {
  return apiRequest<BroadcastResult>('/api/v1/messages/broadcast', {
    method: 'POST',
    body: {
      targetType: payload.targetType,
      groupId: payload.groupId,
      studentIds: payload.studentIds ?? [],
      body: payload.body,
      attachmentFileIds: payload.attachmentFileIds ?? [],
    },
  });
}
