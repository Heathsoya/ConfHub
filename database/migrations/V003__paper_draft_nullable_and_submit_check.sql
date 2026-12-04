-- =============================================================
-- V003：草稿允许标题/摘要为空；提交时补全完整性校验
--
-- 执行要求：
--   1. 本文件含 CREATE OR REPLACE FUNCTION，必须用 omm 执行；
--   2. confhub 和 confhub_test 两个库都要执行；
--   3. ALTER 和 FUNCTION 一起执行，不要只执行一半。
--   4. 整个迁移放在一个事务里：任何一步失败都回滚，避免半应用。
-- =============================================================

BEGIN;

-- 草稿阶段允许 4 个文本字段为空；NULL 表示“未填写”。
ALTER TABLE papers ALTER COLUMN title_zh    DROP NOT NULL;
ALTER TABLE papers ALTER COLUMN title_en    DROP NOT NULL;
ALTER TABLE papers ALTER COLUMN abstract_zh DROP NOT NULL;
ALTER TABLE papers ALTER COLUMN abstract_en DROP NOT NULL;

-- 提交送审前校验：
--   4 个文本非空、MAIN 文件存在、3-5 个关键词、
--   每个关键词中英文都非空、至少一位作者、至少一位通讯作者。
CREATE OR REPLACE FUNCTION validate_paper_submission()
RETURNS TRIGGER AS $$
DECLARE
    v_keyword_count       INT;
    v_keyword_incomplete  INT;
    v_author_count        INT;
    v_corresponding_count INT;
    v_main_file_count     INT;
BEGIN
    IF NEW.status = 'SUBMITTED' AND OLD.status IS DISTINCT FROM 'SUBMITTED' THEN
        IF coalesce(trim(NEW.title_zh), '') = '' THEN
            RAISE EXCEPTION '论文 % 提交前必须填写中文标题', NEW.paper_no;
        END IF;
        IF coalesce(trim(NEW.title_en), '') = '' THEN
            RAISE EXCEPTION '论文 % 提交前必须填写英文标题', NEW.paper_no;
        END IF;
        IF coalesce(trim(NEW.abstract_zh), '') = '' THEN
            RAISE EXCEPTION '论文 % 提交前必须填写中文摘要', NEW.paper_no;
        END IF;
        IF coalesce(trim(NEW.abstract_en), '') = '' THEN
            RAISE EXCEPTION '论文 % 提交前必须填写英文摘要', NEW.paper_no;
        END IF;

        SELECT COUNT(*) INTO v_main_file_count
          FROM paper_files
         WHERE paper_id = NEW.id AND file_type = 'MAIN';
        IF v_main_file_count = 0 THEN
            RAISE EXCEPTION '论文 % 提交前必须上传正文主文件', NEW.paper_no;
        END IF;

        SELECT COUNT(*) INTO v_keyword_count
          FROM paper_keywords WHERE paper_id = NEW.id;
        IF v_keyword_count < 3 OR v_keyword_count > 5 THEN
            RAISE EXCEPTION '论文 % 必须包含 3-5 个关键词，当前为 % 个',
                NEW.paper_no, v_keyword_count;
        END IF;

        SELECT COUNT(*) INTO v_keyword_incomplete
          FROM paper_keywords
         WHERE paper_id = NEW.id
           AND (coalesce(trim(keyword_zh), '') = ''
                OR coalesce(trim(keyword_en), '') = '');
        IF v_keyword_incomplete > 0 THEN
            RAISE EXCEPTION '论文 % 的每个关键词都必须同时填写中英文', NEW.paper_no;
        END IF;

        SELECT COUNT(*) INTO v_author_count
          FROM paper_authors WHERE paper_id = NEW.id;
        IF v_author_count < 1 THEN
            RAISE EXCEPTION '论文 % 至少需要一位作者', NEW.paper_no;
        END IF;

        SELECT COUNT(*) INTO v_corresponding_count
          FROM paper_authors
         WHERE paper_id = NEW.id AND is_corresponding = TRUE;
        IF v_corresponding_count < 1 THEN
            RAISE EXCEPTION '论文 % 至少需要一位通讯作者', NEW.paper_no;
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

COMMIT;
