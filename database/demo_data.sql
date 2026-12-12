-- =============================================================
-- ConfHub 最小演示数据（可重复执行）
-- 依赖：schema.sql + seed.sql 已执行（conference_info id=1、paper_types 等）
-- 说明：
--   1. 用 INSERT ... SELECT ... WHERE NOT EXISTS 保证重复执行不重复插入；
--   2. 会议信息、重要日期是 UPDATE，符合“单行配置”语义；
--   3. 不插入 materials：资料下载需要真实磁盘文件，演示时由管理员上传；
--   4. KEYNOTE 专家这里只建内容记录（user_id 为空），账号型专家在
--      /admin/experts 单独开户，两处共用 experts 表。
-- =============================================================

BEGIN;

-- 1. 会议基本信息
UPDATE conference_info
   SET name          = '2026 数据与智能系统国际会议（ConfHub 2026）',
       introduction  = 'ConfHub 2026 聚焦数据库、大数据与人工智能的交叉研究，为学术界与产业界提供交流平台。会议包含主题报告、专题报告、论文宣讲与圆桌讨论。',
       cfp_text      = '一、征文范围：数据库系统、数据挖掘、机器学习、知识图谱、软件工程与系统安全等。
二、投稿要求：英文或中文全文，包含中英文标题与摘要、3-5 个中英文关键词；正文以 PDF 上传，页数不超过 12 页。
三、评审方式：双盲评审，每篇论文由至少 2 位程序委员会委员评审。
四、重要说明：投稿前请确认通讯作者邮箱唯一；提交后不可修改，录用后需按要求提交定稿。',
       venue         = '杭州国际会议中心',
       contact_email = 'confhub@example.com',
       contact_phone = '0571-88880000',
       updated_at    = CURRENT_TIMESTAMP
 WHERE id = 1;

-- 2. 重要日期（seed 已建 4 行，这里补时间）
UPDATE important_dates
   SET start_at = '2026-06-01 00:00:00', end_at = '2026-09-15 23:59:59'
 WHERE code = 'SUBMISSION_DEADLINE';

UPDATE important_dates
   SET start_at = '2026-10-10 00:00:00', end_at = '2026-10-20 23:59:59'
 WHERE code = 'ACCEPTANCE_NOTICE';

UPDATE important_dates
   SET start_at = '2026-11-01 00:00:00', end_at = '2026-11-15 23:59:59'
 WHERE code = 'CAMERA_READY';

UPDATE important_dates
   SET start_at = '2026-12-18 00:00:00', end_at = '2026-12-20 23:59:59'
 WHERE code = 'CONFERENCE_PERIOD';

-- 3. 主办 / 协办单位
INSERT INTO organizers (name, organizer_type, website_url, display_order)
SELECT '中国计算机学会数据库专业委员会', 'HOST', 'https://www.ccf.org.cn', 1
 WHERE NOT EXISTS (SELECT 1 FROM organizers WHERE name = '中国计算机学会数据库专业委员会');

INSERT INTO organizers (name, organizer_type, website_url, display_order)
SELECT '浙江大学计算机科学与技术学院', 'CO_ORGANIZER', 'https://www.zju.edu.cn', 2
 WHERE NOT EXISTS (SELECT 1 FROM organizers WHERE name = '浙江大学计算机科学与技术学院');

INSERT INTO organizers (name, organizer_type, website_url, display_order)
SELECT '浙江省人工智能学会', 'CO_ORGANIZER', NULL, 3
 WHERE NOT EXISTS (SELECT 1 FROM organizers WHERE name = '浙江省人工智能学会');

-- 4. 专题
INSERT INTO topics (name, description, display_order)
SELECT '数据库与大数据', '分布式数据库、查询优化、事务处理、数据湖与流计算。', 1
 WHERE NOT EXISTS (SELECT 1 FROM topics WHERE name = '数据库与大数据');

INSERT INTO topics (name, description, display_order)
SELECT '人工智能与机器学习', '大模型、知识图谱、推荐系统、多模态学习。', 2
 WHERE NOT EXISTS (SELECT 1 FROM topics WHERE name = '人工智能与机器学习');

INSERT INTO topics (name, description, display_order)
SELECT '软件工程与系统安全', '程序分析、测试、可信软件、系统安全与隐私保护。', 3
 WHERE NOT EXISTS (SELECT 1 FROM topics WHERE name = '软件工程与系统安全');

-- 5. 专家（内容记录，不含账号）
INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'CHAIR', '张伟', 'MALE', '浙江大学', '大会主席，长期从事数据库系统与查询优化研究。', 1
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '张伟' AND expert_type = 'CHAIR');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'CHAIR', '李娜', 'FEMALE', '清华大学', '大会联合主席，研究方向为大数据分析与机器学习系统。', 2
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '李娜' AND expert_type = 'CHAIR');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'COMMITTEE', '王强', 'MALE', '北京大学', '程序委员会委员，研究分布式事务与云数据库。', 1
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '王强' AND expert_type = 'COMMITTEE');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'COMMITTEE', '陈静', 'FEMALE', '上海交通大学', '程序委员会委员，研究知识图谱与语义计算。', 2
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '陈静' AND expert_type = 'COMMITTEE');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'COMMITTEE', '刘洋', 'MALE', '南京大学', '程序委员会委员，研究软件测试与程序分析。', 3
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '刘洋' AND expert_type = 'COMMITTEE');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'KEYNOTE', '赵敏', 'FEMALE', '中国科学院计算技术研究所', '主题报告人，报告方向为新一代智能数据库系统。', 1
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '赵敏' AND expert_type = 'KEYNOTE');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'KEYNOTE', '孙浩然', 'MALE', '阿里巴巴达摩院', '主题报告人，报告方向为大模型与数据管理。', 2
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '孙浩然' AND expert_type = 'KEYNOTE');

INSERT INTO experts (expert_type, name, gender, work_unit, bio, display_order)
SELECT 'KEYNOTE', '周晓', 'FEMALE', '华为云', '主题报告人，报告方向为云原生数据库与高可用架构。', 3
 WHERE NOT EXISTS (SELECT 1 FROM experts WHERE name = '周晓' AND expert_type = 'KEYNOTE');

-- 6. 主题报告 / 专题报告
INSERT INTO reports (topic_id, expert_id, title, summary, report_type, start_at, end_at, location, display_order)
SELECT (SELECT id FROM topics WHERE name = '数据库与大数据'),
       (SELECT id FROM experts WHERE name = '赵敏' AND expert_type = 'KEYNOTE' ORDER BY id LIMIT 1),
       '新一代智能数据库系统：挑战与机遇',
       '介绍智能数据库在查询优化、自动调参与自治运维方面的进展。',
       'KEYNOTE', '2026-12-18 10:00:00', '2026-12-18 11:00:00', '主会场 A', 1
 WHERE NOT EXISTS (SELECT 1 FROM reports WHERE title = '新一代智能数据库系统：挑战与机遇');

INSERT INTO reports (topic_id, expert_id, title, summary, report_type, start_at, end_at, location, display_order)
SELECT (SELECT id FROM topics WHERE name = '人工智能与机器学习'),
       (SELECT id FROM experts WHERE name = '孙浩然' AND expert_type = 'KEYNOTE' ORDER BY id LIMIT 1),
       '大模型时代的数据管理',
       '讨论大模型训练与推理对数据管理系统提出的新需求。',
       'KEYNOTE', '2026-12-18 11:10:00', '2026-12-18 12:10:00', '主会场 A', 2
 WHERE NOT EXISTS (SELECT 1 FROM reports WHERE title = '大模型时代的数据管理');

INSERT INTO reports (topic_id, expert_id, title, summary, report_type, start_at, end_at, location, display_order)
SELECT (SELECT id FROM topics WHERE name = '数据库与大数据'),
       (SELECT id FROM experts WHERE name = '周晓' AND expert_type = 'KEYNOTE' ORDER BY id LIMIT 1),
       '云原生数据库的高可用架构实践',
       '结合华为云数据库实践，介绍存算分离与多副本一致性方案。',
       'KEYNOTE', '2026-12-19 09:00:00', '2026-12-19 10:00:00', '主会场 A', 3
 WHERE NOT EXISTS (SELECT 1 FROM reports WHERE title = '云原生数据库的高可用架构实践');

INSERT INTO reports (topic_id, expert_id, title, summary, report_type, start_at, end_at, location, display_order)
SELECT (SELECT id FROM topics WHERE name = '人工智能与机器学习'),
       (SELECT id FROM experts WHERE name = '陈静' AND expert_type = 'COMMITTEE' ORDER BY id LIMIT 1),
       '知识图谱在垂直领域的落地',
       '专题报告，介绍知识图谱构建与行业应用。',
       'SESSION', '2026-12-19 14:00:00', '2026-12-19 14:40:00', '分会场 B', 4
 WHERE NOT EXISTS (SELECT 1 FROM reports WHERE title = '知识图谱在垂直领域的落地');

INSERT INTO reports (topic_id, expert_id, title, summary, report_type, start_at, end_at, location, display_order)
SELECT (SELECT id FROM topics WHERE name = '软件工程与系统安全'),
       (SELECT id FROM experts WHERE name = '刘洋' AND expert_type = 'COMMITTEE' ORDER BY id LIMIT 1),
       '程序分析的工业实践',
       '专题报告，分享静态分析与缺陷检测在工业界的应用。',
       'SESSION', '2026-12-19 15:00:00', '2026-12-19 15:40:00', '分会场 B', 5
 WHERE NOT EXISTS (SELECT 1 FROM reports WHERE title = '程序分析的工业实践');

-- 7. 会议日程（含住宿）
INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-18', TIME '08:30', TIME '09:30', '现场注册与签到', 'SESSION', '会议中心一层大厅', '请携带有效证件领取会议材料。', 1
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '现场注册与签到' AND item_date = DATE '2026-12-18');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-18', TIME '09:30', TIME '10:00', '开幕式', 'SESSION', '主会场 A', NULL, 2
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '开幕式' AND item_date = DATE '2026-12-18');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-18', TIME '10:00', TIME '12:10', '主题报告', 'SESSION', '主会场 A', '两场主题报告，详见“主题报告”页面。', 3
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '主题报告' AND item_date = DATE '2026-12-18');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-18', TIME '12:10', TIME '13:30', '午餐', 'OTHER', '会议中心二层餐厅', NULL, 4
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '午餐' AND item_date = DATE '2026-12-18');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-19', TIME '09:00', TIME '10:00', '主题报告', 'SESSION', '主会场 A', '云原生数据库主题报告。', 5
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '主题报告' AND item_date = DATE '2026-12-19');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-19', TIME '10:15', TIME '12:00', '论文宣讲（一）', 'SESSION', '分会场 B', NULL, 6
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '论文宣讲（一）' AND item_date = DATE '2026-12-19');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-19', TIME '14:00', TIME '15:40', '专题报告', 'SESSION', '分会场 B', NULL, 7
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '专题报告' AND item_date = DATE '2026-12-19');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-20', TIME '09:00', TIME '11:00', '论文宣讲（二）', 'SESSION', '分会场 B', NULL, 8
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '论文宣讲（二）' AND item_date = DATE '2026-12-20');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-20', TIME '11:00', TIME '11:30', '闭幕式与颁奖', 'SESSION', '主会场 A', NULL, 9
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '闭幕式与颁奖' AND item_date = DATE '2026-12-20');

INSERT INTO schedule_items (item_date, start_time, end_time, title, item_type, location, description, display_order)
SELECT DATE '2026-12-17', TIME '14:00', TIME '20:00', '入住办理', 'ACCOMMODATION', '杭州国际会议中心酒店', '会务组协助办理入住，住宿费用自理。', 0
 WHERE NOT EXISTS (SELECT 1 FROM schedule_items WHERE title = '入住办理' AND item_date = DATE '2026-12-17');

-- 8. 通知（一条紧急 + 两条普通；有效期覆盖会议期间）
INSERT INTO notices (title, content, publisher, is_urgent, valid_from, valid_until)
SELECT '投稿系统开放与截止时间提醒',
       'ConfHub 2026 投稿系统已开放，投稿截止时间为 2026-09-15 23:59。请尽早提交，避免临近截止网络拥堵。',
       '会务组', TRUE, '2026-01-01 00:00:00', '2026-12-31 23:59:59'
 WHERE NOT EXISTS (SELECT 1 FROM notices WHERE title = '投稿系统开放与截止时间提醒');

INSERT INTO notices (title, content, publisher, is_urgent, valid_from, valid_until)
SELECT '会议住宿与交通指南',
       '会议推荐酒店为杭州国际会议中心酒店，参会代表可凭报名信息享受协议价。地铁 1 号线可直达会议中心。',
       '会务组', FALSE, '2026-01-01 00:00:00', '2026-12-31 23:59:59'
 WHERE NOT EXISTS (SELECT 1 FROM notices WHERE title = '会议住宿与交通指南');

INSERT INTO notices (title, content, publisher, is_urgent, valid_from, valid_until)
SELECT '程序委员会评审安排说明',
       '每篇论文至少分配 2 位评审专家，评审意见将在录用通知前返回。请作者关注系统状态更新。',
       '程序委员会', FALSE, '2026-01-01 00:00:00', '2026-12-31 23:59:59'
 WHERE NOT EXISTS (SELECT 1 FROM notices WHERE title = '程序委员会评审安排说明');

-- 9. 参会报名（管理端列表/CSV 演示）
INSERT INTO attendee_registrations (name, email, phone, work_unit, postal_code, attendee_type, remark)
SELECT '林晓', 'linxiao@example.com', '13800000001', '浙江大学', '310027', 'AUTHOR', '需要清真餐'
 WHERE NOT EXISTS (SELECT 1 FROM attendee_registrations WHERE email = 'linxiao@example.com');

INSERT INTO attendee_registrations (name, email, phone, work_unit, postal_code, attendee_type, remark)
SELECT '黄磊', 'huanglei@example.com', '13800000002', '上海交通大学', '200240', 'STUDENT', NULL
 WHERE NOT EXISTS (SELECT 1 FROM attendee_registrations WHERE email = 'huanglei@example.com');

INSERT INTO attendee_registrations (name, email, phone, work_unit, postal_code, attendee_type, remark)
SELECT '吴敏', 'wumin@example.com', '13800000003', '北京大学', '100871', 'EXPERT', '需要停车位'
 WHERE NOT EXISTS (SELECT 1 FROM attendee_registrations WHERE email = 'wumin@example.com');

INSERT INTO attendee_registrations (name, email, phone, work_unit, postal_code, attendee_type, remark)
SELECT '郑爽', 'zhengshuang@example.com', '13800000004', '某科技有限公司', '310000', 'GENERAL', NULL
 WHERE NOT EXISTS (SELECT 1 FROM attendee_registrations WHERE email = 'zhengshuang@example.com');

-- 专题报告数量与 reports 实际行数保持一致
UPDATE topics t
   SET report_count = (SELECT COUNT(*) FROM reports r WHERE r.topic_id = t.id);

COMMIT;
