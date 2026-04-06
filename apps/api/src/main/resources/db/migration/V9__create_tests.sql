-- ============================================================
-- V9 — Tests module
-- ============================================================
-- Depends on:
--   V4  (groups)            — group_id FK
--   V2  (student/teacher profiles, users) — ownership FKs
--
-- Business rules encoded:
--   - tests target exactly ONE of (group_id, student_id) via CHECK
--   - test_results are unique per (test_id, student_id)
--   - rank_in_group is stored (not computed on read) to support
--     fast ranking queries and future analytics
-- ============================================================

-- ─── Enums ───────────────────────────────────────────────────────────────────

CREATE TYPE test_mode AS ENUM (
    'ONLINE',
    'OFFLINE'
);

CREATE TYPE grading_type AS ENUM (
    'SCORE',
    'PERCENT'
);

-- ─── tests ───────────────────────────────────────────────────────────────────

CREATE TABLE tests (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id          UUID          NOT NULL,
    group_id            UUID,
    student_id          UUID,
    title               VARCHAR(255)  NOT NULL,
    test_date           DATE          NOT NULL,
    mode                test_mode     NOT NULL,
    grading_type        grading_type  NOT NULL,
    max_score           NUMERIC(10,2) NOT NULL,
    notes               TEXT,
    created_by_user_id  UUID          NOT NULL,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_tests_teacher
        FOREIGN KEY (teacher_id)         REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_tests_group
        FOREIGN KEY (group_id)           REFERENCES groups (id)            ON DELETE SET NULL,
    CONSTRAINT fk_tests_student
        FOREIGN KEY (student_id)         REFERENCES student_profiles (id)  ON DELETE SET NULL,
    CONSTRAINT fk_tests_created_by
        FOREIGN KEY (created_by_user_id) REFERENCES users (id),
    CONSTRAINT chk_tests_target
        CHECK (
            (group_id   IS NOT NULL AND student_id IS NULL) OR
            (group_id   IS NULL     AND student_id IS NOT NULL)
        ),
    CONSTRAINT chk_tests_max_score
        CHECK (max_score > 0)
);

CREATE INDEX idx_tests_teacher_id ON tests (teacher_id);
CREATE INDEX idx_tests_group_id   ON tests (group_id);
CREATE INDEX idx_tests_student_id ON tests (student_id);
CREATE INDEX idx_tests_test_date  ON tests (test_date DESC);

CREATE TRIGGER set_tests_updated_at
    BEFORE UPDATE ON tests
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

-- ─── test_results ─────────────────────────────────────────────────────────────
-- One row per (test, student).
-- rank_in_group: stored after each bulk entry for fast reads.
-- Ranking uses DENSE strategy: equal scores share the same rank,
-- next distinct score gets consecutive rank (e.g. 1,1,2,3 not 1,1,3,4).
-- Effective score preference: percent_value > score (both nullable).

CREATE TABLE test_results (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id       UUID          NOT NULL,
    test_id          UUID          NOT NULL,
    student_id       UUID          NOT NULL,
    score            NUMERIC(10,2),
    percent_value    NUMERIC(5,2),
    rank_in_group    INTEGER,
    teacher_comment  TEXT,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_tr_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_tr_test
        FOREIGN KEY (test_id)    REFERENCES tests (id)            ON DELETE CASCADE,
    CONSTRAINT fk_tr_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id)  ON DELETE CASCADE,
    CONSTRAINT uq_tr_test_student
        UNIQUE (test_id, student_id)
);

CREATE INDEX idx_tr_teacher_id    ON test_results (teacher_id);
CREATE INDEX idx_tr_test_id       ON test_results (test_id);
CREATE INDEX idx_tr_student_id    ON test_results (student_id);
CREATE INDEX idx_tr_rank          ON test_results (test_id, rank_in_group ASC NULLS LAST);

CREATE TRIGGER set_tr_updated_at
    BEFORE UPDATE ON test_results
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
