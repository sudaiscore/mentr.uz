# Staging Setup

This project now includes a simple staging deployment path for a small MVP stack:

- PostgreSQL
- Spring Boot API with Flyway auto-migrations
- Next.js frontend
- Optional Supabase + Telegram integrations

## Recommended Staging Architecture

For a straightforward single-server staging environment:

1. One Linux VM or container host
2. Docker Engine + Docker Compose plugin installed
3. `docker-compose.staging.yml` running:
   - `postgres`
   - `api`
   - `web`
4. Optional reverse proxy / TLS in front of the web and API containers

This keeps staging easy to reproduce without introducing Kubernetes or extra orchestration.

## Files To Use

- Staging env template: [/.env.staging.example](/D:/claude/mentr.uz/.env.staging.example)
- Staging compose: [/docker-compose.staging.yml](/D:/claude/mentr.uz/docker-compose.staging.yml)
- Backend image: [/apps/api/Dockerfile](/D:/claude/mentr.uz/apps/api/Dockerfile)
- Frontend image: [/apps/web/Dockerfile](/D:/claude/mentr.uz/apps/web/Dockerfile)

## Setup Steps

1. Copy the env template:

```bash
cp .env.staging.example .env.staging
```

2. Fill real values in `.env.staging`:

- `JWT_SECRET`
- `POSTGRES_PASSWORD`
- `DB_PASSWORD`
- `CORS_ALLOWED_ORIGINS`
- `APP_BASE_URL`
- `NEXT_PUBLIC_API_URL`
- `NEXT_PUBLIC_APP_URL`
- `SUPABASE_*` if uploads remain enabled
- `TELEGRAM_*` only if Telegram delivery is enabled

3. Build and start the stack:

```bash
docker compose --env-file .env.staging -f docker-compose.staging.yml up -d --build
```

4. Check logs:

```bash
docker compose --env-file .env.staging -f docker-compose.staging.yml logs -f api
docker compose --env-file .env.staging -f docker-compose.staging.yml logs -f web
```

## Startup Sequence

1. PostgreSQL container starts
2. API starts and runs Flyway migrations automatically
3. Frontend starts after API container startup
4. Run smoke checks:
   - `GET /actuator/health`
   - `/login`
   - teacher `/app/dashboard`
   - parent `/parent/dashboard`
   - student `/student/dashboard`
   - admin `/admin/dashboard`

## Important Notes

- The frontend image bakes `NEXT_PUBLIC_*` values at build time. If staging URLs change, rebuild the web image.
- Production safety validation still applies in staging when `SPRING_PROFILES_ACTIVE=prod`.
- Dev seed accounts are not available in `prod`; use real staging accounts or a deliberate non-prod bootstrap plan.
- If you use an external managed PostgreSQL service instead of the compose `postgres` container, point `DB_URL` to that service and remove or ignore the local `postgres` service.
