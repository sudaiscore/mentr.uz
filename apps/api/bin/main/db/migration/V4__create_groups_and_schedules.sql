-- ============================================================
-- V4 — Groups, group schedules, group student membership
-- ============================================================
-- groups is the tenant-scoped class container.
-- group_schedules holds recurring weekly slots.
-- group_students tracks student membership with lifecycle.
-- ============================================================

-- ─── Enums ───────────────────────────────────────────────────────────────────

CREATE TYPE group_status AS ENUM (
    'ACTIVE',
    'ARCHIVED'
);

CREATE TYPE group_student_status AS ENUM (
    'ACTIVE',
    'LEFT',
    'ARCHIVED'
);

CREATE TYPE payment_due_type AS ENUM (
    'BEGINNING_OF_MONTH',
    'END_OF_MONTH'
);

-- ─── groups ──────────────────────────────────────────────────────────────────

CREATE TABLE groups (
    id                      UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id              UUID           NOT NULL,
    name                    VARCHAR(255)   NOT NULL,
    monthly_fee             NUMERIC(12,2)  NOT NULL,
    payment_due_type        payment_due_type NOT NULL,
    lesson_duration_minutes INT            NOT NULL DEFAULT 120,
    status                  group_status   NOT NULL DEFAULT 'ACTIVE',
    notes                   TEXT,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_groups_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_groups_monthly_fee
        CHECK (monthly_fee > 0),
    CONSTRAINT chk_groups_lesson_duration
        CHECK (lesson_duration_minutes > 0)
);

CREATE INDEX idx_groups_teacher_id     ON groups (teacher_id);
CREATE INDEX idx_groups_status         ON groups (status);
CREATE INDEX idx_groups_teacher_status ON groups (teacher_id, status);

CREATE TRIGGER set_groups_updated_at
    BEFORE UPDATE ON groups
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

-- ─── group_schedules ─────────────────────────────────────────────────────────
-- Recurring weekly schedule rows — one row per day/slot.
-- weekday: 1=Monday … 7=Sunday (ISO 8601).

CREATE TABLE group_schedules (
    id          UUID      PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id  UUID      NOT NULL,
    group_id    UUID      NOT NULL,
    weekday     SMALLINT  NOT NULL,
    start_time  TIME      NOT NULL,
    end_time    TIME      NOT NULL,
    is_active   BOOLEAN   NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_group_schedules_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_schedules_group
        FOREIGN KEY (group_id) REFERENCES groups (id) ON DELETE CASCADE,
    CONSTRAINT chk_group_schedules_weekday
        CHECK (weekday BETWEEN 1 AND 7),
    CONSTRAINT chk_group_schedules_time
        CHECK (end_time > start_time)
);

CREATE INDEX idx_group_schedules_group_id   ON group_schedules (group_id);
CREATE INDEX idx_group_schedules_teacher_id ON group_schedules (teacher_id);

CREATE TRIGGER set_group_schedules_updated_at
    BEFORE UPDATE ON group_schedules
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

-- ─── group_students ───────────────────────────────────────────────────────────
-- Student membership with full lifecycle (joined → active → left/archived).
-- custom_monthly_fee overrides group.monthly_fee for this student if set.

CREATE TABLE group_students (
    id                UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id        UUID             NOT NULL,
    group_id          UUID             NOT NULL,
    student_id        UUID             NOT NULL,
    custom_monthly_fee NUMERIC(12,2),
    joined_at         TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    left_at           TIMESTAMPTZ,
    status            group_student_status NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_group_students_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_students_group
        FOREIGN KEY (group_id) REFERENCES groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_students_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT uq_group_students_membership
        UNIQUE (group_id, student_id)   -- a student appears once per group (historical row)
);

CREATE INDEX idx_group_students_teacher_id ON group_students (teacher_id);
CREATE INDEX idx_group_students_group_id   ON group_students (group_id);
CREATE INDEX idx_group_students_student_id ON group_students (student_id);

-- Partial unique index: at most one ACTIVE membership per student (tenant-scoped).
-- A student who left a group and joins another is still covered — left_at IS NOT NULL
-- makes the old row invisible to this index.
CREATE UNIQUE INDEX uq_group_students_active_per_student
    ON group_students (teacher_id, student_id)
    WHERE status = 'ACTIVE' AND left_at IS NULL;

CREATE TRIGGER set_group_students_updated_at
    BEFORE UPDATE ON group_students
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
