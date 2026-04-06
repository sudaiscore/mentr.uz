-- ============================================================
-- V6 — Attendance records
-- ============================================================
-- attendance_records links a lesson + student to a status.
-- Unique per (lesson_id, student_id) — enforced by constraint and index.
-- Unmarked = record does not exist (not stored as a separate row).
-- Future modules: analytics, risk flagging will aggregate from this table.
-- ============================================================

-- ─── Enum ────────────────────────────────────────────────────────────────────

CREATE TYPE attendance_status AS ENUM (
    'PRESENT',
    'ABSENT',
    'LATE',
    'EXCUSED'
);

-- ─── attendance_records ───────────────────────────────────────────────────────

CREATE TABLE attendance_records (
    id          UUID               PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id  UUID               NOT NULL,
    lesson_id   UUID               NOT NULL,
    student_id  UUID               NOT NULL,
    status      attendance_status  NOT NULL,
    notes       TEXT,
    marked_at   TIMESTAMPTZ        NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ        NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ        NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_attendance_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_attendance_lesson
        FOREIGN KEY (lesson_id)  REFERENCES lessons (id)          ON DELETE CASCADE,
    CONSTRAINT fk_attendance_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id)  ON DELETE CASCADE,
    CONSTRAINT uq_attendance_lesson_student
        UNIQUE (lesson_id, student_id)
);

CREATE INDEX idx_attendance_teacher_id     ON attendance_records (teacher_id);
CREATE INDEX idx_attendance_lesson_id      ON attendance_records (lesson_id);
CREATE INDEX idx_attendance_student_id     ON attendance_records (student_id);
CREATE INDEX idx_attendance_lesson_status  ON attendance_records (lesson_id, status);
CREATE INDEX idx_attendance_student_date   ON attendance_records (student_id, marked_at DESC);

CREATE TRIGGER set_attendance_updated_at
    BEFORE UPDATE ON attendance_records
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
