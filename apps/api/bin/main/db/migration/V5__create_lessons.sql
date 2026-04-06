-- ============================================================
-- V5 — Lessons
-- ============================================================
-- lessons is the core scheduling entity.
-- Generated from group_schedules; also supports manual creation.
-- Attendance, homework, and topic modules will FK to lessons.id.
-- ============================================================

-- ─── lesson_status enum ──────────────────────────────────────────────────────

CREATE TYPE lesson_status AS ENUM (
    'SCHEDULED',
    'COMPLETED',
    'CANCELLED',
    'RESCHEDULED'
);

-- ─── lessons ─────────────────────────────────────────────────────────────────

CREATE TABLE lessons (
    id                       UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id               UUID           NOT NULL,
    group_id                 UUID,                          -- nullable: future individual lessons
    lesson_date              DATE           NOT NULL,
    start_datetime           TIMESTAMPTZ    NOT NULL,
    end_datetime             TIMESTAMPTZ    NOT NULL,
    status                   lesson_status  NOT NULL DEFAULT 'SCHEDULED',
    is_holiday               BOOLEAN        NOT NULL DEFAULT FALSE,
    holiday_animation_key    VARCHAR(100),
    cancellation_reason      TEXT,
    notes                    TEXT,
    created_from_schedule_id UUID,                          -- traceability

    created_at               TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_lessons_teacher
        FOREIGN KEY (teacher_id)    REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_lessons_group
        FOREIGN KEY (group_id)      REFERENCES groups (id)           ON DELETE SET NULL,
    CONSTRAINT fk_lessons_schedule
        FOREIGN KEY (created_from_schedule_id) REFERENCES group_schedules (id) ON DELETE SET NULL,
    CONSTRAINT chk_lessons_datetime
        CHECK (end_datetime > start_datetime)
);

-- ─── Indexes ─────────────────────────────────────────────────────────────────

CREATE INDEX idx_lessons_teacher_id      ON lessons (teacher_id);
CREATE INDEX idx_lessons_group_id        ON lessons (group_id);
CREATE INDEX idx_lessons_lesson_date     ON lessons (lesson_date);
CREATE INDEX idx_lessons_start_datetime  ON lessons (start_datetime);
CREATE INDEX idx_lessons_status          ON lessons (status);
CREATE INDEX idx_lessons_teacher_date    ON lessons (teacher_id, lesson_date);
CREATE INDEX idx_lessons_group_start     ON lessons (group_id, start_datetime);

-- ─── Duplicate prevention: unique per group + start_datetime ─────────────────
-- Prevents double-generation for the same slot.
CREATE UNIQUE INDEX uq_lessons_group_start
    ON lessons (group_id, start_datetime)
    WHERE group_id IS NOT NULL;

-- ─── updated_at trigger ──────────────────────────────────────────────────────

CREATE TRIGGER set_lessons_updated_at
    BEFORE UPDATE ON lessons
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
