-- ============================================================
-- V7 — Infrastructure: uploaded_files
-- ============================================================
-- This migration owns the uploaded_files table.
-- It is intentionally separated from the homework feature
-- migration (V8) because uploaded_files is shared infrastructure:
--   - referenced by homework_attachments (V8)
--   - referenced by homework_submission_files (V8)
--   - will be referenced by future modules (tests, messages, etc.)
--
-- The full file-upload module (storage strategy, pre-signed URLs,
-- virus scanning) will expand this table in a later migration
-- WITHOUT breaking existing FK references.
-- ============================================================

CREATE TABLE uploaded_files (
    id                   UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    original_file_name   VARCHAR(500),
    stored_path          VARCHAR(1000) NOT NULL,
    content_type         VARCHAR(255),
    size_bytes           BIGINT,
    uploaded_by_user_id  UUID          NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_uploaded_files_user
        FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_uploaded_files_user ON uploaded_files (uploaded_by_user_id);

CREATE TRIGGER set_uploaded_files_updated_at
    BEFORE UPDATE ON uploaded_files
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();
