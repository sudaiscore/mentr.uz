import { apiRequest } from './client';

export type FileOwnerType =
  | 'avatar'
  | 'homework_attachment'
  | 'homework_submission'
  | 'message_attachment';

export interface CreateUploadUrlPayload {
  originalName: string;
  mimeType: string;
  fileSize: number;
  ownerType: FileOwnerType;
}

export interface UploadTarget {
  ownerType: FileOwnerType;
  bucketName: string;
  filePath: string;
  uploadUrl: string;
  method: string;
  expiresInSeconds: number;
  headers: Record<string, string>;
}

export interface ConfirmUploadPayload {
  ownerType: FileOwnerType;
  bucketName: string;
  filePath: string;
  originalName: string;
  mimeType: string;
  fileSize: number;
}

export interface UploadedFileRecord {
  id: string;
  ownerType: FileOwnerType;
  bucketName: string;
  filePath: string;
  originalName: string;
  mimeType: string;
  fileSize: number;
  createdAt: string;
}

export function requestUploadUrl(
  payload: CreateUploadUrlPayload,
): Promise<UploadTarget> {
  return apiRequest<UploadTarget>('/api/v1/files/upload-url', {
    method: 'POST',
    body: payload,
  });
}

export function confirmUpload(
  payload: ConfirmUploadPayload,
): Promise<UploadedFileRecord> {
  return apiRequest<UploadedFileRecord>('/api/v1/files/confirm', {
    method: 'POST',
    body: payload,
  });
}

export function deleteUploadedFile(id: string): Promise<void> {
  return apiRequest<void>(`/api/v1/files/${id}`, { method: 'DELETE' });
}
