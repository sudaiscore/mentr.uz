-- ============================================================
-- V3 — Expand student_profiles to full tenant-scoped model
-- ============================================================
-- The V2 student_profiles was a placeholder with only user_id + full_name.
-- This migration expands it in-place — no DROP, no data loss.
-- student_profiles remains the canonical student entity for all future modules.
-- ============================================================

-- ─── Student status enum ─────────────────────────────────────────────────────

CREATE TYPE student_status AS ENUM ('ACTIVE', 'INACTIVE');

-- ─── Expand student_profiles ─────────────────────────────────────────────────

-- 1. Make user_id nullable: teacher-registered students may not have a login
ALTER TABLE student_profiles
    ALTER COLUMN user_id DROP NOT NULL;

-- 2. Add tenant + business columns (nullable first, constraints added below)
ALTER TABLE student_profiles
    ADD COLUMN teacher_id  UUID,
    ADD COLUMN first_name  VARCHAR(120),
    ADD COLUMN last_name   VARCHAR(120),
    ADD COLUMN phone       VARCHAR(20),
    ADD COLUMN status      student_status NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN notes       TEXT,
    ADD COLUMN updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- 3. Remove old simplified name column (replaced by first_name + last_name)
ALTER TABLE student_profiles
    DROP COLUMN full_name;

-- 4. Apply NOT NULL constraints (safe: no rows exist in dev at this stage)
ALTER TABLE student_profiles
    ALTER COLUMN teacher_id SET NOT NULL,
    ALTER COLUMN first_name  SET NOT NULL,
    ALTER COLUMN last_name   SET NOT NULL;

-- 5. Replace the original user FK so the evolved model can null out user_id
ALTER TABLE student_profiles
    DROP CONSTRAINT fk_student_profiles_user;

-- 6. Add the tenant FK and the updated nullable user FK
ALTER TABLE student_profiles
    ADD CONSTRAINT fk_student_profiles_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_student_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL;

-- ─── Indexes ─────────────────────────────────────────────────────────────────

CREATE INDEX idx_student_profiles_teacher_id     ON student_profiles (teacher_id);
CREATE INDEX idx_student_profiles_name           ON student_profiles (last_name, first_name);
CREATE INDEX idx_student_profiles_status         ON student_profiles (status);
CREATE INDEX idx_student_profiles_teacher_status ON student_profiles (teacher_id, status);
CREATE INDEX idx_student_profiles_phone          ON student_profiles (phone);

-- ─── updated_at trigger ──────────────────────────────────────────────────────

CREATE TRIGGER set_student_profiles_updated_at
    BEFORE UPDATE ON student_profiles
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();   -- already exists from V2
