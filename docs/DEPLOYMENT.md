# Deployment Guide

For a practical single-host staging deployment, see [STAGING_SETUP.md](/D:/claude/mentr.uz/docs/STAGING_SETUP.md).

## Services Required

- PostgreSQL
- Backend container or JVM host for Spring Boot API
- Frontend host for Next.js app
- Supabase project and Storage bucket for uploads
- Optional: Telegram bot for outbound notification delivery

## Backend Build / Run

Build:

```bash
pnpm build:api
```

Direct Gradle:

```bash
cd apps/api
./gradlew build
```

Run:

```bash
pnpm dev:api
```

Production-style run:

```bash
cd apps/api
java -jar build/libs/mentr-api.jar
```

Container image:

```bash
docker build -f apps/api/Dockerfile -t mentr-api:staging .
```

## Frontend Build / Run

Build:

```bash
pnpm build:web
```

Run:

```bash
cd apps/web
pnpm start
```

Container image:

```bash
docker build \
  -f apps/web/Dockerfile \
  --build-arg NEXT_PUBLIC_API_URL=https://api-staging.example.com \
  --build-arg NEXT_PUBLIC_APP_URL=https://staging.example.com \
  -t mentr-web:staging .
```

## Database Migrations

Flyway runs automatically on backend startup.

Required:

1. Provision PostgreSQL
2. Set backend DB env vars
3. Start backend
4. Confirm migration success in logs before enabling frontend traffic

## Production Startup Sequence

1. Provision PostgreSQL
2. Create / rotate secrets
3. Configure Supabase bucket and credentials
4. Configure Telegram bot and webhook secret if Telegram delivery is enabled
5. Set backend envs using [apps/api/.env.production.example](/D:/claude/mentr.uz/apps/api/.env.production.example) as template
6. Set frontend envs using [apps/web/.env.production.example](/D:/claude/mentr.uz/apps/web/.env.production.example) as template
7. Start backend and verify health + migration logs
8. Start frontend and verify login pages and API connectivity
9. Run smoke tests for teacher, parent, student, super admin

## Simple Staging Compose Path

This repo now includes:

- [apps/api/Dockerfile](/D:/claude/mentr.uz/apps/api/Dockerfile)
- [apps/web/Dockerfile](/D:/claude/mentr.uz/apps/web/Dockerfile)
- [docker-compose.staging.yml](/D:/claude/mentr.uz/docker-compose.staging.yml)
- [.env.staging.example](/D:/claude/mentr.uz/.env.staging.example)

Recommended command:

```bash
docker compose --env-file .env.staging -f docker-compose.staging.yml up -d --build
```

## Health / Smoke Endpoints

- Backend health: `/actuator/health`
- Frontend public: `/login`, `/signup`
- Teacher: `/app/dashboard`
- Parent: `/parent/dashboard`
- Student: `/student/dashboard`
- Admin: `/admin/dashboard`

## Production Safety Notes

- Run with `SPRING_PROFILES_ACTIVE=prod`
- Do not deploy with `dev` profile
- Do not use the placeholder `JWT_SECRET`
- Do not leave `CORS_ALLOWED_ORIGINS` pointed at localhost
- If Telegram bot is enabled, configure `TELEGRAM_WEBHOOK_SECRET`
