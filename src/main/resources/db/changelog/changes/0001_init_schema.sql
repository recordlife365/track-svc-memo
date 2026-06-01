--liquibase formatted sql

--changeset memo-team:0001 labels:init
CREATE TABLE memos (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL,
    title      TEXT,
    body       TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_memos_user_id ON memos(user_id);
CREATE INDEX idx_memos_user_created ON memos(user_id, created_at);
--rollback DROP TABLE memos;
