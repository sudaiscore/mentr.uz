# Production Launch Checklist

## Infrastructure

- PostgreSQL instance created
- backup strategy enabled
- rollback owner identified
- API runtime host ready
- frontend runtime host ready
- Supabase project and storage buckets ready
- optional Telegram bot created

## Environment

- backend env values set from [apps/api/.env.production.example](/D:/claude/mentr.uz/apps/api/.env.production.example)
- frontend env values set from [apps/web/.env.production.example](/D:/claude/mentr.uz/apps/web/.env.production.example)
- `SPRING_PROFILES_ACTIVE=prod`
- `JWT_SECRET` rotated and non-placeholder
- `CORS_ALLOWED_ORIGINS` set to real public origins only
- Telegram webhook secret set if Telegram is enabled

## Database / Migrations

- migration backup point created
- Flyway migrations applied successfully
- startup logs checked for schema errors

## Safety

- `dev` profile disabled in production
- dev seed accounts not active in production
- localhost URLs removed from production config
- upload storage credentials verified

## Smoke Routes

- backend `/actuator/health`
- frontend `/login`
- teacher `/app/dashboard`
- parent `/parent/dashboard`
- student `/student/dashboard`
- admin `/admin/dashboard`

## Core Flow Smoke Tests

- teacher login + student list
- parent login + linked child view
- student login + homework/tests
- payment list visible
- messaging visible
- notifications visible

## Rollback Basics

- previous backend artifact retained
- previous frontend artifact retained
- DB restore procedure documented
- release owner knows rollback trigger and contact chain
