-- =============================================================
-- ConfHub 基础字典与初始数据
-- 在 schema.sql 之后执行
-- =============================================================

INSERT INTO paper_types (code, name_zh, name_en, display_order) VALUES
('RESEARCH',    '研究论文', 'Research Paper',    1),
('REVIEW',      '综述',     'Review Paper',      2),
('APPLICATION', '应用研究', 'Application Paper', 3);

INSERT INTO paper_statuses (code, name_zh, display_order) VALUES
('DRAFT',            '保存',           1),
('SUBMITTED',        '已提交送审稿',   2),
('UNDER_REVIEW',     '送审中',         3),
('REVIEW_RETURNED',  '评审意见已返回', 4),
('ACCEPTED',         '已录用',         5),
('REJECTED',         '未录用',         6),
('FINAL_SUBMITTED',  '已提交定稿',     7),
('REVISION_REQUESTED','待提交修改稿',  8);

INSERT INTO conference_info (id, name, introduction, venue, contact_email) VALUES
(1, 'ConfHub 学术会议', '会议简介待完善。', '待定', 'confhub@example.com');

INSERT INTO important_dates (code, title, display_order) VALUES
('SUBMISSION_DEADLINE', '投稿截止时间',   1),
('ACCEPTANCE_NOTICE',   '录用通知时间',   2),
('CAMERA_READY',        '定稿提交时间',   3),
('CONFERENCE_PERIOD',   '会议举办时间',   4);

INSERT INTO auto_assignment_policy
    (id, enabled, interval_minutes, required_reviewers, auto_publish)
SELECT 1, FALSE, 30, 2, FALSE
 WHERE NOT EXISTS (SELECT 1 FROM auto_assignment_policy WHERE id = 1);
