-- ============================================================
-- V12 — Align group_schedules.weekday with JPA model
-- ============================================================
-- Hibernate validates GroupSchedule.weekday as INTEGER.
-- Earlier schema versions created the column as SMALLINT.
-- This keeps existing data and normalizes the column type.

ALTER TABLE group_schedules
    ALTER COLUMN weekday TYPE INTEGER;
