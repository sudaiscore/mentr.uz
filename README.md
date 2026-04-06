# mentr.uz

Multi-tenant tutor CRM platform with a Spring Boot backend, Next.js frontend, PostgreSQL, Supabase Storage, in-app notifications, Telegram delivery, and role-based apps for teacher, parent, student, and super admin.

## Architecture Summary

- Backend: Spring Boot 3.2, Java 21, Spring Security, Spring Data JPA, Flyway
- Frontend: Next.js 16 App Router, TypeScript, Tailwind CSS
- Database: PostgreSQL
- File storage: Supabase Storage
- Notifications: in-app first, Telegram optional
- Auth: custom JWT with phone/password login
- Monorepo: pnpm workspace + Gradle wrapper

Detailed architecture: [docs/architecture.md](/D:/claude/mentr.uz/docs/architecture.md)

## Product Roles

- `TEACHER`: manages students, groups, lessons, attendance, homework, tests, payments, messaging, notifications
- `PARENT`: sees linked child data, payments, messages, notifications
- `STUDENT`: sees self data, homework, tests, ranking, payments, messages, notifications
- `SUPER_ADMIN`: platform dashboard, teacher management, audit visibility

## Monorepo Structure

```text
mentr.uz/
├── apps/
│   ├── api/                 # Spring Boot backend
│   └── web/                 # Next.js frontend
├── packages/
│   ├── config/              # shared TS / Prettier config
│   └── types/               # shared frontend types
├── docs/
│   ├── architecture.md
│   ├── DEPLOYMENT.md
│   ├── PRODUCTION_CHECKLIST.md
│   ├── TESTING.md
│   └── HANDOFF_NOTES.md
├── docker-compose.yml
├── package.json
└── README.md
```

## Prerequisites

- Node.js 20+
- pnpm 9+
- Java 21
- PostgreSQL 16+
- Optional for local DB bootstrap: Docker Desktop / Docker Engine

If pnpm is not installed:

```bash
npm install -g pnpm@9.0.0
```

## Local Setup

1. Install workspace dependencies

```bash
pnpm install
```

2. Start PostgreSQL

Option A: local PostgreSQL already running

Option B: docker-compose helper

```bash
pnpm db:up
```

3. Create backend env

```bash
cp apps/api/.env.example apps/api/.env
```

4. Create frontend env

```bash
cp apps/web/.env.local.example apps/web/.env.local
```

5. Set required local values

- Backend:
  - `JWT_SECRET`
  - `DB_URL`
  - `DB_USERNAME`
  - `DB_PASSWORD`
- Frontend:
  - `NEXT_PUBLIC_API_URL`
  - `NEXT_PUBLIC_APP_URL`

## Local Run

Backend:

```bash
pnpm dev:api
```

Frontend:

```bash
pnpm dev:web
```

Useful commands:

```bash
pnpm build:api
pnpm test:api
pnpm build:web
pnpm typecheck:web
```

## Production Environment Checklist

Use these templates:

- Backend local template: [apps/api/.env.example](/D:/claude/mentr.uz/apps/api/.env.example)
- Backend production template: [apps/api/.env.production.example](/D:/claude/mentr.uz/apps/api/.env.production.example)
- Frontend local template: [apps/web/.env.local.example](/D:/claude/mentr.uz/apps/web/.env.local.example)
- Frontend production template: [apps/web/.env.production.example](/D:/claude/mentr.uz/apps/web/.env.production.example)

Mandatory backend values for launch:

- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET` with a strong non-placeholder value
- `CORS_ALLOWED_ORIGINS` set to explicit public frontend origin(s)
- `APP_BASE_URL`

Mandatory backend values if uploads remain enabled:

- `SUPABASE_URL`
- `SUPABASE_SERVICE_ROLE_KEY`
- `SUPABASE_STORAGE_BUCKET`

Mandatory backend values if Telegram delivery is enabled:

- `TELEGRAM_BOT_TOKEN`
- `TELEGRAM_BOT_USERNAME`
- `TELEGRAM_WEBHOOK_SECRET`

Mandatory frontend values for launch:

- `NEXT_PUBLIC_API_URL`
- `NEXT_PUBLIC_APP_URL`

## Dev Seed Accounts

Available only when backend runs with `SPRING_PROFILES_ACTIVE=dev`.

- Super admin: `+998901234560 / changeme1`
- Teacher: `+998901234567 / changeme1`
- Parent: `+998901234568 / changeme1`
- Student: `+998901234569 / changeme1`

Production must not run with the `dev` profile.

## Security / Safety Notes

- `JWT_SECRET` is required and must not use the placeholder in production
- CORS is explicit-origin only; wildcard origins are not allowed by the production validator
- Telegram webhook is public but can validate `X-Telegram-Bot-Api-Secret-Token`
- Uploads are validated by file type and file size in backend
- Dev seed data is isolated behind the `dev` profile
- Production startup now validates unsafe defaults when `prod` profile is active

## Automated Test Coverage

The backend integration suite now covers load-bearing flows:

- auth register/login
- teacher student CRUD basics
- parent/student ownership restrictions
- payment generation and status transitions
- messaging access matrix
- notification owner-only access
- admin access restrictions

Testing guide: [docs/TESTING.md](/D:/claude/mentr.uz/docs/TESTING.md)

## Deployment / Ops Docs

- Deployment guide: [docs/DEPLOYMENT.md](/D:/claude/mentr.uz/docs/DEPLOYMENT.md)
- Staging setup: [docs/STAGING_SETUP.md](/D:/claude/mentr.uz/docs/STAGING_SETUP.md)
- Production checklist: [docs/PRODUCTION_CHECKLIST.md](/D:/claude/mentr.uz/docs/PRODUCTION_CHECKLIST.md)
- Handoff notes: [docs/HANDOFF_NOTES.md](/D:/claude/mentr.uz/docs/HANDOFF_NOTES.md)

## Known Limitations

- Click / Payme gateway callbacks are not implemented yet
- Realtime messaging is not implemented yet
- Telegram delivery works only when bot credentials are configured
- Parent direct conversation creation UX is still limited by available lookup endpoints
- Payment model is monthly ledger only; refunds and gateway reconciliation are future work

## Recommended Next Handoff Areas

- Click / Payme gateway integration on top of `payment_transactions`
- CI pipeline for backend tests + frontend build
- real production webhook setup for Telegram
- browser-level smoke tests for role flows
