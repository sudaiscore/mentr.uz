-- ============================================================
-- V2 — Core auth tables (users, profiles, refresh tokens)
-- ============================================================
-- Flyway owns this schema. Hibernate ddl-auto=validate only.
-- ============================================================

-- ─── Enum ────────────────────────────────────────────────────────────────────

CREATE TYPE user_role AS ENUM (
    'SUPER_ADMIN',
    'TEACHER',
    'PARENT',
    'STUDENT'
);

-- ─── users ───────────────────────────────────────────────────────────────────

CREATE TABLE users (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    phone         VARCHAR(20)  NOT NULL,
    password_hash TEXT         NOT NULL,
    role          user_role    NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_phone UNIQUE (phone)
);

CREATE INDEX idx_users_phone    ON users (phone);
CREATE INDEX idx_users_role     ON users (role);
CREATE INDEX idx_users_active   ON users (is_active);

-- ─── teacher_profiles ────────────────────────────────────────────────────────

CREATE TABLE teacher_profiles (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL,
    full_name  VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_teacher_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_teacher_profiles_user UNIQUE (user_id)
);

CREATE INDEX idx_teacher_profiles_user_id ON teacher_profiles (user_id);

-- ─── parent_profiles ─────────────────────────────────────────────────────────

CREATE TABLE parent_profiles (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL,
    full_name  VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_parent_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_parent_profiles_user UNIQUE (user_id)
);

CREATE INDEX idx_parent_profiles_user_id ON parent_profiles (user_id);

-- ─── student_profiles ────────────────────────────────────────────────────────

CREATE TABLE student_profiles (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL,
    full_name  VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_student_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_student_profiles_user UNIQUE (user_id)
);

CREATE INDEX idx_student_profiles_user_id ON student_profiles (user_id);

-- ─── refresh_tokens ──────────────────────────────────────────────────────────
-- Stored as a bcrypt hash, never the raw token value.

CREATE TABLE refresh_tokens (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL,
    token_hash TEXT        NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_user_id    ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_token_hash ON refresh_tokens (token_hash);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);

-- ─── login_attempt_logs ──────────────────────────────────────────────────────
-- Append-only audit log — no FK to users (supports logging unknown phones).

CREATE TABLE login_attempt_logs (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    phone        VARCHAR(20) NOT NULL,
    success      BOOLEAN     NOT NULL,
    ip_address   VARCHAR(45),                    -- supports IPv6
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_login_attempt_logs_phone        ON login_attempt_logs (phone);
CREATE INDEX idx_login_attempt_logs_attempted_at ON login_attempt_logs (attempted_at DESC);
CREATE INDEX idx_login_attempt_logs_success      ON login_attempt_logs (success);

-- ─── updated_at trigger ──────────────────────────────────────────────────────
-- Auto-update updated_at on every UPDATE for the users table.

CREATE OR REPLACE FUNCTION trigger_set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER set_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
