-- ============================================================
-- V11 — Expand uploaded_files for Supabase-backed uploads
-- ============================================================
-- Minimal metadata additions for the MVP upload foundation:
--   - bucket_name: which Supabase bucket stores the object
--   - owner_type: feature/use-case classification
--   - teacher_id: tenant association for teacher/student uploads
-- ============================================================

ALTER TABLE uploaded_files
    ADD COLUMN bucket_name VARCHAR(255),
    ADD COLUMN owner_type VARCHAR(64),
    ADD COLUMN teacher_id UUID;

ALTER TABLE uploaded_files
    ADD CONSTRAINT fk_uploaded_files_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE SET NULL;

CREATE INDEX idx_uploaded_files_teacher ON uploaded_files (teacher_id);

CREATE UNIQUE INDEX uq_uploaded_files_bucket_path
    ON uploaded_files (bucket_name, stored_path)
    WHERE bucket_name IS NOT NULL;
