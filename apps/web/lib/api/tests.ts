import { apiRequest } from './client';

// ─── Types ────────────────────────────────────────────────────────────────────

export type TestMode       = 'ONLINE' | 'OFFLINE';
export type GradingType    = 'SCORE' | 'PERCENT';

export interface TestResult {
  id: string;
  studentId: string;
  studentFirstName: string;
  studentLastName: string;
  score: number | null;
  percentValue: number | null;
  rankInGroup: number | null;
  teacherComment: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface TestRankingItem {
  rank: number;
  studentId: string;
  studentFirstName: string;
  studentLastName: string;
  score: number | null;
  percentValue: number | null;
  effectiveScore: number;
  teacherComment: string | null;
}

export interface TestListItem {
  id: string;
  title: string;
  testDate: string; // "yyyy-MM-dd"
  mode: TestMode;
  gradingType: GradingType;
  maxScore: number;
  groupId: string | null;
  groupName: string | null;
  studentId: string | null;
  studentFullName: string | null;
  resultCount: number;
  createdAt: string;
}

export interface TestDetail extends TestListItem {
  notes: string | null;
  updatedAt: string;
  results: TestResult[];
}

export interface TestPageResponse {
  content: TestListItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface CreateTestPayload {
  title: string;
  testDate: string;
  mode: TestMode;
  gradingType: GradingType;
  maxScore: number;
  notes?: string;
  groupId?: string;
  studentId?: string;
}

export interface TestResultItemPayload {
  studentId: string;
  score?: number;
  percentValue?: number;
  teacherComment?: string;
}

// ─── API calls ────────────────────────────────────────────────────────────────

export function listTests(params?: {
  groupId?: string;
  studentId?: string;
  page?: number;
  size?: number;
}): Promise<TestPageResponse> {
  const q = new URLSearchParams();
  if (params?.groupId)   q.set('groupId',   params.groupId);
  if (params?.studentId) q.set('studentId', params.studentId);
  if (params?.page != null) q.set('page', String(params.page));
  if (params?.size != null) q.set('size', String(params.size));
  return apiRequest<TestPageResponse>(`/api/v1/tests?${q}`);
}

export function getTest(id: string): Promise<TestDetail> {
  return apiRequest<TestDetail>(`/api/v1/tests/${id}`);
}

export function createTest(payload: CreateTestPayload): Promise<TestDetail> {
  return apiRequest<TestDetail>('/api/v1/tests', {
    method: 'POST',
    body: payload,
  });
}

export function enterTestResults(
  testId: string,
  results: TestResultItemPayload[],
): Promise<TestResult[]> {
  return apiRequest<TestResult[]>(`/api/v1/tests/${testId}/results`, {
    method: 'POST',
    body: { results },
  });
}

export function getTestRanking(testId: string): Promise<TestRankingItem[]> {
  return apiRequest<TestRankingItem[]>(`/api/v1/tests/${testId}/ranking`);
}
