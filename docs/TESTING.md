# Testing Guide

## Backend Automated Tests

Run:

```bash
pnpm test:api
```

Current load-bearing integration coverage:

- auth register/login
- teacher student CRUD basics
- parent/student ownership restrictions
- payments generation and transitions
- messaging access matrix
- notification owner-only access
- admin access restrictions

## Frontend Verification

Run:

```bash
pnpm build:web
pnpm typecheck:web
```

## Manual Smoke Pass

Teacher:

- login
- student list/create
- group list/create
- attendance save
- homework create
- tests create/results
- payments generate/manual transaction
- messages
- notifications

Parent:

- login
- linked child visible
- payments visible
- messages visible
- notifications visible

Student:

- login
- dashboard data visible
- homework list/submission
- tests/ranking
- payments visible
- messages visible
- notifications visible

Super admin:

- login
- dashboard loads
- teachers list
- teacher detail
- activate/suspend

## Suggested CI Gate

Minimum recommended gate before deploy:

1. `pnpm build:api`
2. `pnpm test:api`
3. `pnpm build:web`
4. smoke check `/actuator/health`
