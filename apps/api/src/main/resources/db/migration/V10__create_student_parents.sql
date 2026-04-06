-- ============================================================
-- V10 — Parent to student links
-- ============================================================
-- Canonical relationship table used for parent-scoped access.
-- A parent can see a student only through this table.
-- ============================================================

CREATE TABLE student_parents (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID        NOT NULL,
    parent_id  UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_student_parents_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_student_parents_parent
        FOREIGN KEY (parent_id) REFERENCES parent_profiles (id) ON DELETE CASCADE,
    CONSTRAINT uq_student_parents_parent_student UNIQUE (parent_id, student_id)
);

CREATE INDEX idx_student_parents_parent_id  ON student_parents (parent_id);
CREATE INDEX idx_student_parents_student_id ON student_parents (student_id);

CREATE TRIGGER set_student_parents_updated_at
    BEFORE UPDATE ON student_parents
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
