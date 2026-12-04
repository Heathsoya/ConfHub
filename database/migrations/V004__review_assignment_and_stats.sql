-- =============================================================
-- V004：M4 论文管理与自动分配
--   1. review_rounds 增加 required_reviewers（目标专家数）
--   2. 统计视图（投稿趋势、录用率、专家负载排名）
--   3. 自动分配候选视图（关键词命中、邮箱 COI、同单位提示）
--
-- 本文件不含函数/触发器，可用应用账号执行；建议仍用 omm 统一执行。
-- =============================================================

BEGIN;

ALTER TABLE review_rounds
    ADD COLUMN required_reviewers INT NOT NULL DEFAULT 2;

ALTER TABLE review_rounds
    ADD CONSTRAINT ck_review_rounds_required
    CHECK (required_reviewers BETWEEN 1 AND 5);

-- 投稿趋势：按月统计
CREATE OR REPLACE VIEW v_submission_trend AS
SELECT to_char(submitted_at, 'YYYY-MM') AS month,
       COUNT(*) AS paper_count
FROM papers
WHERE submitted_at IS NOT NULL
GROUP BY to_char(submitted_at, 'YYYY-MM')
ORDER BY month;

-- 录用统计
CREATE OR REPLACE VIEW v_decision_stats AS
SELECT COUNT(*) AS decided_count,
       SUM(CASE WHEN decision = 'ACCEPTED' THEN 1 ELSE 0 END) AS accepted_count,
       SUM(CASE WHEN decision = 'REJECTED' THEN 1 ELSE 0 END) AS rejected_count,
       CASE WHEN COUNT(*) = 0 THEN 0
            ELSE ROUND(
                SUM(CASE WHEN decision = 'ACCEPTED' THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2)
       END AS acceptance_rate
FROM papers
WHERE decision IS NOT NULL;

-- 专家负载排名：窗口函数
CREATE OR REPLACE VIEW v_reviewer_load_rank AS
SELECT reviewer_id,
       pending_count,
       completed_count,
       total_count,
       RANK() OVER (ORDER BY pending_count DESC, reviewer_id) AS load_rank
FROM v_reviewer_workload;

-- 自动分配候选：关键词命中 + 邮箱 COI + 同单位提示
CREATE OR REPLACE VIEW v_paper_reviewer_candidates AS
SELECT p.id AS paper_id,
       rp.user_id AS reviewer_id,
       COALESCE(up.real_name, u.email) AS reviewer_name,
       u.email,
       up.work_unit AS reviewer_work_unit,
       rp.max_papers,
       rp.available,
       COALESCE((
           SELECT COUNT(DISTINCT pk.id)
           FROM paper_keywords pk
           JOIN reviewer_keywords rk ON rk.reviewer_id = rp.user_id
           WHERE pk.paper_id = p.id
             AND (
               (rk.keyword_zh IS NOT NULL AND pk.keyword_zh IS NOT NULL
                AND lower(rk.keyword_zh) = lower(pk.keyword_zh))
               OR
               (rk.keyword_en IS NOT NULL AND pk.keyword_en IS NOT NULL
                AND lower(rk.keyword_en) = lower(pk.keyword_en))
             )
       ), 0) AS keyword_matches,
       EXISTS (
           SELECT 1 FROM paper_authors pa
           WHERE pa.paper_id = p.id AND pa.email IS NOT NULL
             AND lower(pa.email) = lower(u.email)
       ) AS author_email_conflict,
       EXISTS (
           SELECT 1 FROM papers p2
           JOIN users su ON su.id = p2.submitter_id
           WHERE p2.id = p.id AND lower(su.email) = lower(u.email)
       ) AS submitter_email_conflict,
       CASE WHEN up.work_unit IS NOT NULL AND EXISTS (
           SELECT 1
           FROM paper_authors pa3
           JOIN author_affiliations aa ON aa.paper_author_id = pa3.id
           WHERE pa3.paper_id = p.id
             AND aa.affiliation_name ILIKE '%' || up.work_unit || '%'
       ) THEN TRUE ELSE FALSE END AS same_unit_hint
FROM papers p
JOIN reviewer_profiles rp ON rp.available = TRUE
JOIN users u ON u.id = rp.user_id
JOIN user_roles ur ON ur.user_id = rp.user_id AND ur.role = 'REVIEWER'
LEFT JOIN user_profiles up ON up.user_id = rp.user_id;

-- 视图由 omm 创建，应用账号需要显式 SELECT 权限
GRANT SELECT ON v_submission_trend TO confhub_app;
GRANT SELECT ON v_decision_stats TO confhub_app;
GRANT SELECT ON v_reviewer_load_rank TO confhub_app;
GRANT SELECT ON v_paper_reviewer_candidates TO confhub_app;

COMMIT;
