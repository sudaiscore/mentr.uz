# Handoff Notes

## Current State

The MVP currently includes:

- auth and JWT
- teacher, parent, student, super-admin flows
- students, groups, lessons, attendance
- homework, tests
- payments ledger foundation
- messaging
- in-app notifications
- Telegram notification delivery layer
- Supabase-backed uploads

## Important Future Work

### Payment Gateway Integration

Recommended extension path:

- keep `payments` as the monthly ledger source of truth
- append real gateway transactions into `payment_transactions`
- use `transaction_reference` for provider transaction IDs
- keep manual cash entries supported
- do not bypass the payment recalculation helper in [PaymentServiceImpl.java](/D:/claude/mentr.uz/apps/api/src/main/java/uz/mentr/api/payment/PaymentServiceImpl.java)

### Messaging / Notifications

- realtime delivery is not implemented
- Telegram is notification-only, not chat transport
- delivery logs already support skipped / sent / failed tracking

### Uploads

- metadata deletion is implemented
- physical object deletion is still a follow-up

## Launch Risks Still Worth Watching

- payment gateway callbacks not implemented
- frontend browser smoke tests are still manual
- no CI pipeline is documented in repo yet
- Telegram requires real bot credentials and webhook registration

## Recommended Ownership Split

- Java backend dev: payment gateway, Telegram webhook ops, further integration tests
- Frontend dev: browser smoke automation, UX polish, payment checkout UI when backend is ready
- DevOps: deploy pipeline, secret management, DB backup / rollback
