-- =============================================================
-- V005：M5 会议征文写作要求
--   conference_info 增加 cfp_text，供前台“会议征文”页面使用。
-- =============================================================

BEGIN;

ALTER TABLE conference_info ADD COLUMN cfp_text TEXT;

COMMIT;
