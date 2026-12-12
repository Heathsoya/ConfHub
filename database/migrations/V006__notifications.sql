-- =============================================================
-- V006：站内通知中心
--   - 业务事件（提交、分配、评审返回、修改请求、决定、轮次发布）
--     写入 notifications；
--   - 与业务动作同一事务，避免状态变更和通知不一致。
-- 应用账号可直接执行。
-- =============================================================

BEGIN;

CREATE TABLE notifications (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type         VARCHAR(50)  NOT NULL,
    title        VARCHAR(300) NOT NULL,
    content      TEXT,
    related_type VARCHAR(30),
    related_id   BIGINT,
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at      TIMESTAMP,
    CONSTRAINT ck_notifications_type CHECK (type IN (
        'PAPER_SUBMITTED', 'REVIEW_ASSIGNED', 'REVIEW_SUBMITTED',
        'REVIEW_RETURNED', 'REVISION_REQUESTED', 'DECISION', 'ROUND_PUBLISHED'))
);

CREATE INDEX idx_notifications_user_unread
    ON notifications (user_id, is_read, created_at DESC);

COMMIT;
