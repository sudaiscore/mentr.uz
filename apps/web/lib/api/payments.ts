import { apiRequest } from './client';

export type PaymentStatus = 'unpaid' | 'partial' | 'paid' | 'overdue' | 'cancelled';
export type PaymentMethod = 'cash' | 'click' | 'payme';

export interface PaymentTransaction {
  id: string;
  amount: number;
  method: PaymentMethod;
  transactionReference: string | null;
  notes: string | null;
  paidByUserId: string | null;
  receivedByUserId: string | null;
  paidAt: string;
  createdAt: string;
}

export interface PaymentListItem {
  id: string;
  studentId: string;
  studentFullName: string;
  studentPhone: string | null;
  groupId: string | null;
  groupName: string | null;
  billingMonth: string;
  expectedAmount: number;
  paidAmount: number;
  outstandingAmount: number;
  dueDate: string;
  status: PaymentStatus;
  createdAt: string;
  updatedAt: string;
}

export interface PaymentDetail extends PaymentListItem {
  transactions: PaymentTransaction[];
}

export interface PaymentPageResponse {
  content: PaymentListItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface GenerateMonthlyPaymentsResponse {
  billingMonth: string;
  created: number;
  skipped: number;
}

export interface CreateManualPaymentPayload {
  amount: number;
  method: PaymentMethod;
  transactionReference?: string;
  notes?: string;
}

export function listPayments(params?: {
  month?: string;
  groupId?: string;
  studentId?: string;
  status?: PaymentStatus;
  page?: number;
  size?: number;
}): Promise<PaymentPageResponse> {
  const query = new URLSearchParams();
  if (params?.month) query.set('month', params.month);
  if (params?.groupId) query.set('groupId', params.groupId);
  if (params?.studentId) query.set('studentId', params.studentId);
  if (params?.status) query.set('status', params.status);
  if (params?.page != null) query.set('page', String(params.page));
  if (params?.size != null) query.set('size', String(params.size));
  const suffix = query.toString();
  return apiRequest<PaymentPageResponse>(`/api/v1/payments${suffix ? `?${suffix}` : ''}`);
}

export function getPayment(id: string): Promise<PaymentDetail> {
  return apiRequest<PaymentDetail>(`/api/v1/payments/${id}`);
}

export function generateMonthlyPayments(billingMonth: string): Promise<GenerateMonthlyPaymentsResponse> {
  return apiRequest<GenerateMonthlyPaymentsResponse>('/api/v1/payments/generate', {
    method: 'POST',
    body: { billingMonth },
  });
}

export function addManualPaymentTransaction(
  id: string,
  payload: CreateManualPaymentPayload,
): Promise<PaymentDetail> {
  return apiRequest<PaymentDetail>(`/api/v1/payments/${id}/manual-transaction`, {
    method: 'POST',
    body: {
      amount: payload.amount,
      method: payload.method,
      transactionReference: payload.transactionReference,
      notes: payload.notes,
    },
  });
}

export function cancelPayment(id: string): Promise<PaymentDetail> {
  return apiRequest<PaymentDetail>(`/api/v1/payments/${id}/cancel`, { method: 'POST' });
}
