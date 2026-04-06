-- ============================================================
-- V8 — Homework module
-- ============================================================
-- Depends on:
--   V7  (uploaded_files) — for attachment and submission file FKs
--   V5  (lessons)        — for optional lesson traceability FK
--   V4  (groups)         — for group homework FK
--   V2  (student/teacher profiles) — for ownership FKs
--
-- Business rules encoded here:
--   - homework targets exactly ONE of (group_id, student_id) via CHECK constraint
--   - homework_submissions are unique per (homework_id, student_id)
--   - submission status tracks lifecycle: SUBMITTED → REVIEWED | RETURNED
--   - all tables cascade-delete from the parent (homework or submission)
-- ============================================================

-- ─── homework_status enum ─────────────────────────────────────────────────────

CREATE TYPE homework_status AS ENUM (
    'ASSIGNED',     -- implied: homework exists, no submission for this student yet
    'SUBMITTED',    -- student has submitted
    'REVIEWED',     -- teacher approved / scored
    'RETURNED'      -- teacher returned for revision
);

-- ─── homework ────────────────────────────────────────────────────────────────

CREATE TABLE homework (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id          UUID          NOT NULL,
    group_id            UUID,
    student_id          UUID,
    lesson_id           UUID,
    title               VARCHAR(255)  NOT NULL,
    description         TEXT,
    assigned_date       DATE          NOT NULL,
    created_by_user_id  UUID          NOT NULL,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_homework_teacher
        FOREIGN KEY (teacher_id)         REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_homework_group
        FOREIGN KEY (group_id)           REFERENCES groups (id)            ON DELETE SET NULL,
    CONSTRAINT fk_homework_student
        FOREIGN KEY (student_id)         REFERENCES student_profiles (id)  ON DELETE SET NULL,
    CONSTRAINT fk_homework_lesson
        FOREIGN KEY (lesson_id)          REFERENCES lessons (id)            ON DELETE SET NULL,
    CONSTRAINT fk_homework_created_by
        FOREIGN KEY (created_by_user_id) REFERENCES users (id),
    -- Exactly one assignment target must be non-null
    CONSTRAINT chk_homework_target
        CHECK (
            (group_id IS NOT NULL AND student_id IS NULL) OR
            (group_id IS NULL     AND student_id IS NOT NULL)
        )
);

CREATE INDEX idx_homework_teacher_id    ON homework (teacher_id);
CREATE INDEX idx_homework_group_id      ON homework (group_id);
CREATE INDEX idx_homework_student_id    ON homework (student_id);
CREATE INDEX idx_homework_assigned_date ON homework (assigned_date DESC);

CREATE TRIGGER set_homework_updated_at
    BEFORE UPDATE ON homework
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

-- ─── homework_attachments ────────────────────────────────────────────────────
-- Teacher-provided files attached to a homework assignment.

CREATE TABLE homework_attachments (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    homework_id  UUID        NOT NULL,
    file_id      UUID        NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hw_attach_homework
        FOREIGN KEY (homework_id) REFERENCES homework (id)       ON DELETE CASCADE,
    CONSTRAINT fk_hw_attach_file
        FOREIGN KEY (file_id)     REFERENCES uploaded_files (id) ON DELETE CASCADE,
    CONSTRAINT uq_hw_attach
        UNIQUE (homework_id, file_id)
);

CREATE INDEX idx_hw_attach_homework ON homework_attachments (homework_id);

-- ─── homework_submissions ─────────────────────────────────────────────────────

CREATE TABLE homework_submissions (
    id                   UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id           UUID             NOT NULL,
    homework_id          UUID             NOT NULL,
    student_id           UUID             NOT NULL,
    status               homework_status  NOT NULL DEFAULT 'SUBMITTED',
    submitted_at         TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    score                NUMERIC(10,2),
    teacher_comment      TEXT,
    reviewed_at          TIMESTAMPTZ,
    reviewed_by_user_id  UUID,
    created_at           TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hw_sub_teacher
        FOREIGN KEY (teacher_id)         REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_hw_sub_homework
        FOREIGN KEY (homework_id)        REFERENCES homework (id)          ON DELETE CASCADE,
    CONSTRAINT fk_hw_sub_student
        FOREIGN KEY (student_id)         REFERENCES student_profiles (id)  ON DELETE CASCADE,
    CONSTRAINT fk_hw_sub_reviewed_by
        FOREIGN KEY (reviewed_by_user_id) REFERENCES users (id),
    CONSTRAINT uq_hw_sub_unique
        UNIQUE (homework_id, student_id)
);

CREATE INDEX idx_hw_sub_teacher_id  ON homework_submissions (teacher_id);
CREATE INDEX idx_hw_sub_homework_id ON homework_submissions (homework_id);
CREATE INDEX idx_hw_sub_student_id  ON homework_submissions (student_id);
CREATE INDEX idx_hw_sub_status      ON homework_submissions (status);

CREATE TRIGGER set_hw_sub_updated_at
    BEFORE UPDATE ON homework_submissions
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

-- ─── homework_submission_files ────────────────────────────────────────────────
-- Student-uploaded files for a specific submission.

CREATE TABLE homework_submission_files (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id UUID        NOT NULL,
    file_id       UUID        NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_hw_sub_file_submission
        FOREIGN KEY (submission_id) REFERENCES homework_submissions (id) ON DELETE CASCADE,
    CONSTRAINT fk_hw_sub_file_file
        FOREIGN KEY (file_id)       REFERENCES uploaded_files (id)       ON DELETE CASCADE,
    CONSTRAINT uq_hw_sub_file
        UNIQUE (submission_id, file_id)
);

CREATE INDEX idx_hw_sub_file_sub ON homework_submission_files (submission_id);
