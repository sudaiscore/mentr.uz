-- ============================================================
-- V16 — Notifications MVP foundation
-- ============================================================

CREATE TYPE notification_event_type AS ENUM (
    'lesson_reminder',
    'lesson_cancelled',
    'homework_assigned',
    'test_result_published',
    'attendance_absent',
    'attendance_streak_absent',
    'system'
);

CREATE TYPE notification_channel AS ENUM (
    'in_app',
    'telegram'
);

CREATE TYPE notification_delivery_status AS ENUM (
    'pending',
    'sent',
    'failed',
    'skipped'
);

CREATE TABLE notifications (
    id                  UUID                    PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id          UUID,
    user_id             UUID                    NOT NULL,
    event_type          notification_event_type NOT NULL,
    title               VARCHAR(255)            NOT NULL,
    body                TEXT                    NOT NULL,
    related_entity_type VARCHAR(50),
    related_entity_id   UUID,
    channel             notification_channel    NOT NULL DEFAULT 'in_app',
    is_read             BOOLEAN                 NOT NULL DEFAULT FALSE,
    read_at             TIMESTAMPTZ,
    scheduled_for       TIMESTAMPTZ,
    sent_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ             NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_notifications_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_id
    ON notifications (user_id);
CREATE INDEX idx_notifications_teacher_id
    ON notifications (teacher_id);
CREATE INDEX idx_notifications_event_type
    ON notifications (event_type);
CREATE INDEX idx_notifications_user_read_created_at
    ON notifications (user_id, is_read, created_at DESC);

CREATE TABLE notification_preferences (
    id           UUID                    PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id   UUID                    NOT NULL,
    target_role  user_role               NOT NULL,
    event_type   notification_event_type NOT NULL,
    via_in_app   BOOLEAN                 NOT NULL DEFAULT TRUE,
    via_telegram BOOLEAN                 NOT NULL DEFAULT FALSE,
    is_enabled   BOOLEAN                 NOT NULL DEFAULT TRUE,
    group_id     UUID,
    student_id   UUID,
    created_at   TIMESTAMPTZ             NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ             NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_notification_preferences_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_preferences_group
        FOREIGN KEY (group_id) REFERENCES groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_preferences_student
        FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE
);

CREATE INDEX idx_notification_preferences_teacher_id
    ON notification_preferences (teacher_id);
CREATE INDEX idx_notification_preferences_target_role
    ON notification_preferences (target_role);
CREATE INDEX idx_notification_preferences_event_type
    ON notification_preferences (event_type);
CREATE UNIQUE INDEX uq_notification_preferences_default
    ON notification_preferences (teacher_id, target_role, event_type)
    WHERE group_id IS NULL AND student_id IS NULL;

CREATE TRIGGER set_notification_preferences_updated_at
    BEFORE UPDATE ON notification_preferences
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TABLE notification_delivery_logs (
    id                UUID                         PRIMARY KEY DEFAULT gen_random_uuid(),
    notification_id   UUID                         NOT NULL,
    channel           notification_channel         NOT NULL,
    status            notification_delivery_status NOT NULL,
    provider_response JSONB,
    sent_at           TIMESTAMPTZ,
    created_at        TIMESTAMPTZ                  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_notification_delivery_logs_notification
        FOREIGN KEY (notification_id) REFERENCES notifications (id) ON DELETE CASCADE
);

CREATE INDEX idx_notification_delivery_logs_notification_id
    ON notification_delivery_logs (notification_id);
CREATE INDEX idx_notification_delivery_logs_channel_status
    ON notification_delivery_logs (channel, status);
