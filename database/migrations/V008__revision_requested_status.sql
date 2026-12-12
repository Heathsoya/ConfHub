-- =============================================================
-- V008：多轮评审简化版的“待提交修改稿”状态
--   REVIEW_RETURNED → REVISION_REQUESTED → SUBMITTED → 下一轮
-- 应用账号可直接执行。
-- =============================================================

BEGIN;

INSERT INTO paper_statuses (code, name_zh, display_order)
SELECT 'REVISION_REQUESTED', '待提交修改稿', 8
 WHERE NOT EXISTS (
     SELECT 1 FROM paper_statuses WHERE code = 'REVISION_REQUESTED'
 );

COMMIT;
