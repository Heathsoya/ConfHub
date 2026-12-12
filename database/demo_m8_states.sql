-- =============================================================
-- 演示状态补充：让“每个功能”都有可操作入口
-- 依赖：demo_data.sql + demo_academic.sql + demo_m7.sql
-- 可重复执行；只修改演示论文 CF-2026-D02 的状态并补通知
-- =============================================================

BEGIN;

-- 1. CF-2026-D02 进入“待提交修改稿”，供作者演示替换正文/重新提交
UPDATE papers
   SET status = 'REVISION_REQUESTED', updated_at = current_timestamp
 WHERE paper_no = 'CF-2026-D02'
   AND status = 'REVIEW_RETURNED';

INSERT INTO paper_status_history
    (paper_id, from_status, to_status, changed_by, remark)
SELECT p.id, 'REVIEW_RETURNED', 'REVISION_REQUESTED',
       (SELECT u.id FROM users u
          JOIN user_roles r ON r.user_id = u.id
         WHERE r.role = 'ADMIN' ORDER BY u.id LIMIT 1),
       '演示数据：管理员要求修改'
  FROM papers p
 WHERE p.paper_no = 'CF-2026-D02'
   AND p.status = 'REVISION_REQUESTED'
   AND NOT EXISTS (
       SELECT 1 FROM paper_status_history h
        WHERE h.paper_id = p.id AND h.to_status = 'REVISION_REQUESTED'
   );

INSERT INTO notifications
    (user_id, type, title, content, related_type, related_id, is_read)
SELECT p.submitter_id, 'REVISION_REQUESTED', '论文需要修改',
       '论文 ' || p.paper_no || ' 需要修改，请替换正文后重新提交。',
       'PAPER', p.id, FALSE
  FROM papers p
 WHERE p.paper_no = 'CF-2026-D02'
   AND NOT EXISTS (
       SELECT 1 FROM notifications n
        WHERE n.user_id = p.submitter_id AND n.related_id = p.id
          AND n.title = '论文需要修改'
   );

-- 2. reviewer06 在 CF-2026-D06 上有一条“待评审”任务，补一条未读通知
INSERT INTO notifications
    (user_id, type, title, content, related_type, related_id, is_read)
SELECT u.id, 'ROUND_PUBLISHED', '评审方案已发布',
       '论文 ' || p.paper_no || ' 的评审方案已发布，请及时提交评审。',
       'PAPER', p.id, FALSE
  FROM users u, papers p
 WHERE u.email = 'reviewer06@demo.confhub.local'
   AND p.paper_no = 'CF-2026-D06'
   AND NOT EXISTS (
       SELECT 1 FROM notifications n
        WHERE n.user_id = u.id AND n.related_id = p.id
          AND n.title = '评审方案已发布'
   );

COMMIT;
