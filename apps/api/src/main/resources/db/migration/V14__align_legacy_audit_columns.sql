-- ============================================================
-- V14 — Align legacy audit columns with JPA base entity
-- ============================================================
-- Several older tables predate the shared BaseEntity audit model.
-- Add the missing columns so Hibernate validate passes consistently.

ALTER TABLE teacher_profiles
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE parent_profiles
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE refresh_tokens
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE login_attempt_logs
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

UPDATE login_attempt_logs
SET created_at = COALESCE(attempted_at, created_at),
    updated_at = COALESCE(attempted_at, updated_at);

CREATE TRIGGER set_teacher_profiles_updated_at
    BEFORE UPDATE ON teacher_profiles
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TRIGGER set_parent_profiles_updated_at
    BEFORE UPDATE ON parent_profiles
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TRIGGER set_refresh_tokens_updated_at
    BEFORE UPDATE ON refresh_tokens
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TRIGGER set_login_attempt_logs_updated_at
    BEFORE UPDATE ON login_attempt_logs
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
