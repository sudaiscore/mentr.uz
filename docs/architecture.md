# mentr.uz — Architecture Overview

## What is mentr.uz?

**mentr.uz** is a multi-tenant CRM SaaS platform for individual tutors. Each tutor is a *tenant owner* — all student, group, lesson, payment, and attendance data is scoped to their `teacher_profiles.id`.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | Next.js 16, TypeScript, Tailwind CSS, Framer Motion, Lottie |
| Backend | Java 21, Spring Boot 3.2, Spring Security, Spring Data JPA |
| Database | PostgreSQL 16 (hosted on Supabase in production) |
| Migrations | Flyway |
| Auth | Custom JWT (phone + password login) — **not** Supabase Auth |
| File Storage | Supabase Storage |
| Notifications | In-app + optional Telegram Bot delivery |
| Build | Gradle (Kotlin DSL), pnpm workspaces |

---

## Monorepo Structure

```
mentr.uz/
├── apps/
│   ├── web/          # Next.js frontend (App Router)
│   └── api/          # Spring Boot backend
├── packages/
│   ├── config/       # Shared ESLint, Prettier, tsconfig
│   └── types/        # Shared TypeScript types
├── docs/             # Architecture docs
├── docker-compose.yml
└── README.md
```

---

## Multi-Tenancy Model

- **Tenant** = one teacher (tutor)
- Tenant ID = `teacher_profiles.id`
- Every business entity (students, groups, lessons, payments, etc.) has a `teacher_id` FK
- All service queries must include a `teacher_id` filter — enforced at the service layer
- Role-based access: `TEACHER` | `PARENT` | `STUDENT` | `SUPER_ADMIN`

---

## Backend Package Structure

```
uz/mentr/api/
├── MentrApplication.java
├── config/
│   ├── SecurityConfig.java       # Spring Security (JWT, stateless)
│   ├── AppConfig.java            # CORS, shared beans
│   └── security/
│       └── JwtAuthenticationFilter.java
├── common/
│   ├── exception/
│   │   ├── ApiException.java
│   │   └── GlobalExceptionHandler.java
│   ├── response/
│   │   └── ApiResponse.java
│   └── util/
│       └── JwtUtil.java
├── health/
│   └── HealthController.java     # GET /health
└── auth/
    ├── AuthController.java       # /api/v1/auth/*
    ├── AuthService.java
    ├── AuthServiceImpl.java
    └── dto/
        ├── LoginRequest.java
        ├── LoginResponse.java
        └── RefreshTokenRequest.java
```

Current business modules already present as sibling packages include `students`, `groups`, `lessons`, `attendance`, `homework`, `tests`, `payments`, `messaging`, `notifications`, `telegram`, `upload`, and `admin`.

---

## Frontend Route Structure

| Route Group | Prefix | Layout |
|---|---|---|
| Public | `/`, `/features`, `/pricing`, `/faq`, `/login`, `/signup` | Public nav + footer |
| Teacher | `/app/*` | Sidebar with 11 nav sections |
| Parent | `/parent/*` | Minimal sidebar (emerald) |
| Student | `/student/*` | Minimal sidebar (amber) |
| Admin | `/admin/*` | Minimal sidebar (rose) |

Route protection is handled via **Next.js proxy middleware** in the web app and role-aware client guards.

---

## Authentication Flow

```
POST /api/v1/auth/login  →  { accessToken, refreshToken }
     ↓
Browser stores accessToken + refreshToken in local storage for MVP
     ↓
All API requests: Authorization: Bearer <accessToken>
     ↓
Access token expires → POST /api/v1/auth/refresh → new accessToken
```

---

## Database Migration Conventions

- Files in `apps/api/src/main/resources/db/migration/`
- Naming: `V{n}__{description}.sql` (e.g. `V2__create_users.sql`)
- Flyway runs on startup; `ddl-auto=validate` means JPA never modifies the schema
- All tables: `id UUID PRIMARY KEY`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`
- All tenant-bound tables: `teacher_id UUID REFERENCES teacher_profiles(id)`
