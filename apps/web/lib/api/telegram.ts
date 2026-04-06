import { apiRequest } from './client';

export interface TelegramLinkStatus {
  linked: boolean;
  botUsername: string | null;
  telegramUsername: string | null;
  firstName: string | null;
  linkedAt: string | null;
}

export interface TelegramConnectTokenResponse {
  token: string;
  expiresAt: string;
  botUsername: string | null;
  connectUrl: string | null;
}

export function getTelegramLinkStatus(): Promise<TelegramLinkStatus> {
  return apiRequest<TelegramLinkStatus>('/api/v1/telegram/link-status');
}

export function createTelegramConnectToken(): Promise<TelegramConnectTokenResponse> {
  return apiRequest<TelegramConnectTokenResponse>('/api/v1/telegram/connect-token', {
    method: 'POST',
  });
}

export function unlinkTelegram(): Promise<TelegramLinkStatus> {
  return apiRequest<TelegramLinkStatus>('/api/v1/telegram/unlink', {
    method: 'DELETE',
  });
}
