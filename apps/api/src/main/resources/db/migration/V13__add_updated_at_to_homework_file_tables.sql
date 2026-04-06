-- ============================================================
-- V13 — Add updated_at audit columns to homework file tables
-- ============================================================
-- HomeworkAttachment and HomeworkSubmissionFile inherit BaseEntity,
-- so Hibernate validates both created_at and updated_at.

ALTER TABLE homework_attachments
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE homework_submission_files
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

CREATE TRIGGER set_homework_attachments_updated_at
    BEFORE UPDATE ON homework_attachments
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TRIGGER set_homework_submission_files_updated_at
    BEFORE UPDATE ON homework_submission_files
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
