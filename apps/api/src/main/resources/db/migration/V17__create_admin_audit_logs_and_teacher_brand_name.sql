ALTER TABLE teacher_profiles
    ADD COLUMN IF NOT EXISTS brand_name VARCHAR(255);

CREATE TABLE IF NOT EXISTS admin_audit_logs (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_user_id UUID        NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    action        VARCHAR(100) NOT NULL,
    target_type   VARCHAR(50),
    target_id     UUID,
    description   TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_admin_audit_logs_admin_user_id
    ON admin_audit_logs(admin_user_id);

CREATE INDEX IF NOT EXISTS idx_admin_audit_logs_target
    ON admin_audit_logs(target_type, target_id);

CREATE INDEX IF NOT EXISTS idx_admin_audit_logs_created_at
    ON admin_audit_logs(created_at DESC);

DROP TRIGGER IF EXISTS set_admin_audit_logs_updated_at ON admin_audit_logs;
CREATE TRIGGER set_admin_audit_logs_updated_at
    BEFORE UPDATE ON admin_audit_logs
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
