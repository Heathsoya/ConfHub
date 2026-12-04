-- =============================================================
-- ConfHub 触发器
-- 说明：openGauss 只有 sysadmin 能在 public schema 中创建函数，
--       所以本脚本需要用管理员账号执行（例如初始用户 omm），
--       而不是应用账号 confhub_app。
-- 执行示例：
--   gsql -d confhub -U omm -f triggers.sql
-- =============================================================

-- 自动维护 updated_at
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 复用触发器
CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

CREATE TRIGGER trg_user_profiles_updated_at
    BEFORE UPDATE ON user_profiles
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

CREATE TRIGGER trg_reviewer_profiles_updated_at
    BEFORE UPDATE ON reviewer_profiles
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

CREATE TRIGGER trg_notices_updated_at
    BEFORE UPDATE ON notices
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

CREATE TRIGGER trg_papers_updated_at
    BEFORE UPDATE ON papers
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

CREATE TRIGGER trg_reviews_updated_at
    BEFORE UPDATE ON reviews
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

CREATE TRIGGER trg_conference_info_updated_at
    BEFORE UPDATE ON conference_info
    FOR EACH ROW EXECUTE PROCEDURE set_updated_at();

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

CREATE TRIGGER trg_papers_submission_check
    BEFORE UPDATE ON papers
    FOR EACH ROW EXECUTE PROCEDURE validate_paper_submission();
