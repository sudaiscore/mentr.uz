-- ============================================================
-- V15 — Messaging foundation
-- ============================================================
-- Supports:
-- - direct teacher ↔ parent
-- - direct teacher ↔ student
-- - group chats
-- - broadcast announcements
-- ============================================================

CREATE TYPE conversation_type AS ENUM (
    'direct_teacher_parent',
    'direct_teacher_student',
    'group_chat',
    'broadcast'
);

CREATE TYPE message_type AS ENUM (
    'text',
    'image',
    'file',
    'system'
);

CREATE TABLE conversations (
    id                 UUID              PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id         UUID              NOT NULL,
    type               conversation_type NOT NULL,
    group_id           UUID,
    title              VARCHAR(255),
    created_by_user_id UUID              NOT NULL,
    created_at         TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ       NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_conversations_teacher
        FOREIGN KEY (teacher_id) REFERENCES teacher_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_conversations_group
        FOREIGN KEY (group_id) REFERENCES groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_conversations_created_by_user
        FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_conversations_teacher_id ON conversations (teacher_id);
CREATE INDEX idx_conversations_type       ON conversations (type);
CREATE INDEX idx_conversations_group_id   ON conversations (group_id);

CREATE UNIQUE INDEX uq_conversations_group_chat_per_group
    ON conversations (teacher_id, group_id)
    WHERE type = 'group_chat';

CREATE TRIGGER set_conversations_updated_at
    BEFORE UPDATE ON conversations
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TABLE conversation_participants (
    id                   UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id      UUID        NOT NULL,
    user_id              UUID        NOT NULL,
    joined_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_read_message_id UUID,
    is_muted             BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_conversation_participants_conversation
        FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_conversation_participants_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_conversation_participants_conversation_user
        UNIQUE (conversation_id, user_id)
);

CREATE INDEX idx_conversation_participants_conversation_id
    ON conversation_participants (conversation_id);
CREATE INDEX idx_conversation_participants_user_id
    ON conversation_participants (user_id);

CREATE TABLE messages (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID         NOT NULL,
    sender_user_id  UUID         NOT NULL,
    message_type    message_type NOT NULL DEFAULT 'text',
    body            TEXT,
    is_pinned       BOOLEAN      NOT NULL DEFAULT FALSE,
    sent_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    edited_at       TIMESTAMPTZ,
    deleted_at      TIMESTAMPTZ,

    CONSTRAINT fk_messages_conversation
        FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT fk_messages_sender_user
        FOREIGN KEY (sender_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_messages_conversation_sent_at_desc
    ON messages (conversation_id, sent_at DESC);
CREATE INDEX idx_messages_sender_user_id
    ON messages (sender_user_id);

CREATE TABLE message_attachments (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID        NOT NULL,
    file_id    UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_message_attachments_message
        FOREIGN KEY (message_id) REFERENCES messages (id) ON DELETE CASCADE,
    CONSTRAINT fk_message_attachments_file
        FOREIGN KEY (file_id) REFERENCES uploaded_files (id) ON DELETE RESTRICT,
    CONSTRAINT uq_message_attachments_message_file
        UNIQUE (message_id, file_id)
);

CREATE INDEX idx_message_attachments_message_id ON message_attachments (message_id);
CREATE INDEX idx_message_attachments_file_id    ON message_attachments (file_id);
