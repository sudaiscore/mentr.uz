CREATE TABLE user_telegram_links (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL,
    telegram_user_id  BIGINT NOT NULL,
    telegram_chat_id  BIGINT NOT NULL,
    username          VARCHAR(255),
    first_name        VARCHAR(255),
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    linked_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_user_telegram_links_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_user_telegram_links_user_id
        UNIQUE (user_id),
    CONSTRAINT uq_user_telegram_links_telegram_user_id
        UNIQUE (telegram_user_id)
);

CREATE INDEX idx_user_telegram_links_telegram_chat_id
    ON user_telegram_links (telegram_chat_id);

CREATE TRIGGER set_user_telegram_links_updated_at
    BEFORE UPDATE ON user_telegram_links
    FOR EACH ROW
    EXECUTE FUNCTION trigger_set_updated_at();

CREATE TABLE telegram_connect_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL,
    token_hash  VARCHAR(128) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_telegram_connect_tokens_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_telegram_connect_tokens_token_hash
        UNIQUE (token_hash)
);

CREATE INDEX idx_telegram_connect_tokens_user_id
    ON telegram_connect_tokens (user_id);

CREATE INDEX idx_telegram_connect_tokens_expires_at
    ON telegram_connect_tokens (expires_at);
