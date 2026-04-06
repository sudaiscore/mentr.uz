/**
 * @mentr/types
 *
 * Shared TypeScript type definitions for the mentr.uz platform.
 * These types are shared across the frontend application.
 * Backend uses its own Java DTOs (in apps/api).
 */

// ─── Generic API ─────────────────────────────────────────────────────────────

export interface ApiResponse<T = unknown> {
  success: boolean;
  data: T;
  message?: string;
  timestamp: string;
}

export interface ApiError {
  success: false;
  error: {
    code: string;
    message: string;
    details?: Record<string, string[]>;
  };
  timestamp: string;
}

export interface PaginatedResponse<T = unknown> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

// ─── Auth ─────────────────────────────────────────────────────────────────────

export type UserRole = 'TEACHER' | 'PARENT' | 'STUDENT' | 'ADMIN';

export interface AuthUser {
  id: string;
  phone: string;
  role: UserRole;
  fullName: string;
  tenantId: string; // teacher_profiles.id for tenant-scoped requests
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  expiresIn: number; // seconds
}

// ─── Common ───────────────────────────────────────────────────────────────────

export interface SelectOption<T = string> {
  label: string;
  value: T;
}

export type Locale = 'uz' | 'ru' | 'en';

// TODO: Add domain-specific types as features are built
// e.g. Student, Group, Lesson, Payment, etc.
