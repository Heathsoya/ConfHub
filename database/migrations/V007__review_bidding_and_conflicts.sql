-- =============================================================
-- V007：审稿人竞标 + 正式 COI
--   - review_bids：软偏好（EAGER/WILLING/NEUTRAL/RELUCTANT）
--   - review_conflicts：硬排除（主动声明 + 原因）
--   - 候选视图扩展见 V009（视图 owner 是 omm，需 omm 执行并授权）
-- 应用账号可直接执行。
-- =============================================================

BEGIN;

CREATE TABLE review_bids (
    id          BIGSERIAL    PRIMARY KEY,
    paper_id    BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    reviewer_id BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    preference  VARCHAR(20)  NOT NULL,
    note        VARCHAR(500),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_bids UNIQUE (paper_id, reviewer_id),
    CONSTRAINT ck_review_bids_preference CHECK
        (preference IN ('EAGER', 'WILLING', 'NEUTRAL', 'RELUCTANT'))
);

CREATE INDEX idx_review_bids_paper ON review_bids (paper_id);
CREATE INDEX idx_review_bids_reviewer ON review_bids (reviewer_id);

CREATE TABLE review_conflicts (
    id          BIGSERIAL    PRIMARY KEY,
    paper_id    BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    reviewer_id BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason      VARCHAR(500) NOT NULL,
    declared_by BIGINT       REFERENCES users (id) ON DELETE SET NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_conflicts UNIQUE (paper_id, reviewer_id)
);

CREATE INDEX idx_review_conflicts_paper ON review_conflicts (paper_id);

COMMIT;
