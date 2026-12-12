-- =============================================================
-- V009：候选视图追加竞标和声明 COI
--   视图 v_paper_reviewer_candidates 的 owner 是 omm（V004 创建），
--   因此本文件必须用 omm 执行，并把 SELECT 授权给 confhub_app。
--   依赖 V007 的 review_bids / review_conflicts。
-- =============================================================

BEGIN;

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
       ) THEN TRUE ELSE FALSE END AS same_unit_hint,
       rb.preference AS bid_preference,
       CASE WHEN rc.id IS NOT NULL THEN TRUE ELSE FALSE END AS declared_conflict
FROM papers p
JOIN reviewer_profiles rp ON rp.available = TRUE
JOIN users u ON u.id = rp.user_id
JOIN user_roles ur ON ur.user_id = rp.user_id AND ur.role = 'REVIEWER'
LEFT JOIN user_profiles up ON up.user_id = rp.user_id
LEFT JOIN review_bids rb
       ON rb.paper_id = p.id AND rb.reviewer_id = rp.user_id
LEFT JOIN review_conflicts rc
       ON rc.paper_id = p.id AND rc.reviewer_id = rp.user_id;

GRANT SELECT ON v_paper_reviewer_candidates TO confhub_app;

COMMIT;
