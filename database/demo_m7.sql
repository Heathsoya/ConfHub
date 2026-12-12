-- =============================================================
-- ConfHub M7 演示数据：竞标 / 利益冲突 / 站内通知
-- 依赖：demo_data.sql + demo_academic.sql + V006–V009
-- 可重复执行：全部使用 NOT EXISTS / 唯一约束保护
-- 只导入开发库 confhub，不要导入 confhub_test
-- =============================================================

BEGIN;

-- 1. 竞标：覆盖 SUBMITTED 和 REVIEW_RETURNED 论文
INSERT INTO review_bids (paper_id, reviewer_id, preference, note)
SELECT p.id, u.id, d.preference, d.note
FROM (VALUES
    ('CF-2026-D05', 'reviewer01@demo.confhub.local', 'EAGER',     '方向高度匹配'),
    ('CF-2026-D05', 'reviewer02@demo.confhub.local', 'WILLING',   '可以评审'),
    ('CF-2026-D05', 'reviewer03@demo.confhub.local', 'RELUCTANT', '近期负载较高'),
    ('CF-2026-D05', 'reviewer04@demo.confhub.local', 'NEUTRAL',   NULL),
    ('CF-2026-D10', 'reviewer05@demo.confhub.local', 'EAGER',     '推荐系统方向'),
    ('CF-2026-D10', 'reviewer06@demo.confhub.local', 'WILLING',   NULL),
    ('CF-2026-D10', 'reviewer07@demo.confhub.local', 'EAGER',     '多模态相关'),
    ('CF-2026-D10', 'reviewer08@demo.confhub.local', 'NEUTRAL',   NULL),
    ('CF-2026-D17', 'reviewer08@demo.confhub.local', 'EAGER',     '安全方向匹配'),
    ('CF-2026-D17', 'reviewer09@demo.confhub.local', 'WILLING',   NULL),
    ('CF-2026-D17', 'reviewer10@demo.confhub.local', 'RELUCTANT', '时间有限'),
    ('CF-2026-D02', 'reviewer03@demo.confhub.local', 'EAGER',     '云原生数据库'),
    ('CF-2026-D02', 'reviewer04@demo.confhub.local', 'WILLING',   NULL),
    ('CF-2026-D19', 'reviewer07@demo.confhub.local', 'EAGER',     '缺陷预测方向'),
    ('CF-2026-D19', 'reviewer10@demo.confhub.local', 'WILLING',   NULL)
) AS d(paper_no, email, preference, note)
JOIN papers p ON p.paper_no = d.paper_no
JOIN users u ON u.email = d.email
WHERE NOT EXISTS (
    SELECT 1 FROM review_bids rb
    WHERE rb.paper_id = p.id AND rb.reviewer_id = u.id
);

-- 2. 正式 COI：两位专家主动回避
INSERT INTO review_conflicts (paper_id, reviewer_id, reason, declared_by)
SELECT p.id, u.id, d.reason, u.id
FROM (VALUES
    ('CF-2026-D05', 'reviewer02@demo.confhub.local', '与作者同单位且存在合作'),
    ('CF-2026-D17', 'reviewer09@demo.confhub.local', '与作者存在师生关系')
) AS d(paper_no, email, reason)
JOIN papers p ON p.paper_no = d.paper_no
JOIN users u ON u.email = d.email
WHERE NOT EXISTS (
    SELECT 1 FROM review_conflicts rc
    WHERE rc.paper_id = p.id AND rc.reviewer_id = u.id
);

-- 3. 站内通知（演示未读/已读和关联论文）
-- 管理员：新论文待分配
INSERT INTO notifications (user_id, type, title, content, related_type, related_id, is_read)
SELECT u.id, 'PAPER_SUBMITTED', '新论文待分配',
       '论文 ' || p.paper_no || ' 已提交送审，请创建评审方案。',
       'PAPER', p.id, FALSE
FROM users u
JOIN user_roles r ON r.user_id = u.id AND r.role = 'ADMIN'
JOIN papers p ON p.paper_no IN ('CF-2026-D05', 'CF-2026-D10', 'CF-2026-D17')
WHERE NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.user_id = u.id AND n.related_id = p.id
      AND n.title = '新论文待分配'
);

-- 作者：评审意见已返回
INSERT INTO notifications (user_id, type, title, content, related_type, related_id, is_read)
SELECT u.id, 'REVIEW_RETURNED', '评审意见已返回',
       '论文 ' || p.paper_no || ' 的全部评审意见已返回，请等待录用决定。',
       'PAPER', p.id, FALSE
FROM users u
JOIN papers p ON p.submitter_id = u.id
WHERE p.paper_no IN ('CF-2026-D02', 'CF-2026-D19')
  AND NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.user_id = u.id AND n.related_id = p.id
      AND n.title = '评审意见已返回'
);

-- 评审：历史分配提醒（已读）
INSERT INTO notifications (user_id, type, title, content, related_type, related_id, is_read, read_at)
SELECT u.id, 'REVIEW_ASSIGNED', '新的评审任务',
       '论文 ' || p.paper_no || ' 已分配给您评审。',
       'PAPER', p.id, TRUE, current_timestamp
FROM users u
JOIN papers p ON p.paper_no = 'CF-2026-D01'
WHERE u.email = 'reviewer01@demo.confhub.local'
  AND NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.user_id = u.id AND n.related_id = p.id
      AND n.title = '新的评审任务'
);

-- 管理员：待决定提醒
INSERT INTO notifications (user_id, type, title, content, related_type, related_id, is_read)
SELECT u.id, 'REVIEW_RETURNED', '论文评审已返回',
       '论文 ' || p.paper_no || ' 的评审意见已全部返回，请做出决定。',
       'PAPER', p.id, FALSE
FROM users u
JOIN user_roles r ON r.user_id = u.id AND r.role = 'ADMIN'
JOIN papers p ON p.paper_no IN ('CF-2026-D02', 'CF-2026-D19')
WHERE NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.user_id = u.id AND n.related_id = p.id
      AND n.title = '论文评审已返回'
);

COMMIT;
