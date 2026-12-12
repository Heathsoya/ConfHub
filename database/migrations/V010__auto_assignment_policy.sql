-- =============================================================
-- V010：定时自动分配策略（单行配置）
-- 应用账号可直接执行。
-- =============================================================

BEGIN;

CREATE TABLE IF NOT EXISTS auto_assignment_policy (
    id                 INT       PRIMARY KEY,
    enabled            BOOLEAN   NOT NULL DEFAULT FALSE,
    interval_minutes   INT       NOT NULL DEFAULT 30,
    required_reviewers INT       NOT NULL DEFAULT 2,
    auto_publish       BOOLEAN   NOT NULL DEFAULT FALSE,
    last_run_at        TIMESTAMP,
    updated_by         BIGINT    REFERENCES users (id) ON DELETE SET NULL,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_auto_assignment_policy_single CHECK (id = 1),
    CONSTRAINT ck_auto_assignment_interval CHECK (interval_minutes BETWEEN 1 AND 10080),
    CONSTRAINT ck_auto_assignment_required CHECK (required_reviewers BETWEEN 1 AND 5)
);

INSERT INTO auto_assignment_policy
    (id, enabled, interval_minutes, required_reviewers, auto_publish)
SELECT 1, FALSE, 30, 2, FALSE
 WHERE NOT EXISTS (SELECT 1 FROM auto_assignment_policy WHERE id = 1);

COMMIT;
