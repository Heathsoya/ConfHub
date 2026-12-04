-- =============================================================
-- ConfHub 学术流程演示数据（可重复执行）
-- 依赖：schema.sql + seed.sql + demo_data.sql + V001–V005
-- 说明：
--   1. 演示账号统一密码：Demo@2026（BCrypt 哈希写死在下方）；
--   2. 论文先以 DRAFT 插入，补齐作者/关键词/文件后再 UPDATE 到 SUBMITTED，
--      因此会真实触发 validate_paper_submission 触发器；
--   3. 所有论文共用 database/demo_assets/ConfHub-Demo-Paper.pdf，
--      执行前需复制到 backend/uploads/papers/demo/sample-paper.pdf；
--   4. 使用临时表组织数据，重复执行只会补齐缺失行，不会重复插入。
-- =============================================================

BEGIN;

DROP TABLE IF EXISTS tmp_demo_user;
DROP TABLE IF EXISTS tmp_demo_reviewer_kw;
DROP TABLE IF EXISTS tmp_demo_paper;
DROP TABLE IF EXISTS tmp_demo_coauthor;
DROP TABLE IF EXISTS tmp_demo_assignment;

-- ---------- 0. 账号与角色 ----------
CREATE TEMP TABLE tmp_demo_user (
    email  VARCHAR(255),
    name   VARCHAR(100),
    gender VARCHAR(10),
    unit   VARCHAR(200),
    zip    VARCHAR(20),
    role   VARCHAR(20)
);

INSERT INTO tmp_demo_user VALUES
('author01@demo.confhub.local', '林晓', 'FEMALE', '浙江大学', '310027', 'AUTHOR'),
('author02@demo.confhub.local', '黄磊', 'MALE',   '上海交通大学', '200240', 'AUTHOR'),
('author03@demo.confhub.local', '吴敏', 'FEMALE', '北京大学', '100871', 'AUTHOR'),
('reviewer01@demo.confhub.local', '王建国', 'MALE',   '清华大学', '100084', 'REVIEWER'),
('reviewer02@demo.confhub.local', '李明',   'MALE',   '北京大学', '100871', 'REVIEWER'),
('reviewer03@demo.confhub.local', '张华',   'MALE',   '浙江大学', '310027', 'REVIEWER'),
('reviewer04@demo.confhub.local', '刘芳',   'FEMALE', '上海交通大学', '200240', 'REVIEWER'),
('reviewer05@demo.confhub.local', '陈晨',   'FEMALE', '南京大学', '210023', 'REVIEWER'),
('reviewer06@demo.confhub.local', '杨帆',   'MALE',   '中国科学技术大学', '230026', 'REVIEWER'),
('reviewer07@demo.confhub.local', '赵磊',   'MALE',   '华中科技大学', '430074', 'REVIEWER'),
('reviewer08@demo.confhub.local', '周婷',   'FEMALE', '西安交通大学', '710049', 'REVIEWER'),
('reviewer09@demo.confhub.local', '徐鹏',   'MALE',   '哈尔滨工业大学', '150001', 'REVIEWER'),
('reviewer10@demo.confhub.local', '孙悦',   'FEMALE', '中山大学', '510275', 'REVIEWER');

-- 所有演示账号密码均为 Demo@2026
INSERT INTO users (email, password_hash)
SELECT d.email, '$2a$10$I2IQweMAq6PgprC.rW.CpexOQkCO1hxvdvsDY1aA6APLTp5rmh65.'
FROM tmp_demo_user d
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.email = d.email);

INSERT INTO user_roles (user_id, role)
SELECT u.id, d.role
FROM tmp_demo_user d
JOIN users u ON u.email = d.email
WHERE NOT EXISTS (
    SELECT 1 FROM user_roles r WHERE r.user_id = u.id AND r.role = d.role
);

INSERT INTO user_profiles (user_id, real_name, gender, work_unit, postal_code)
SELECT u.id, d.name, d.gender, d.unit, d.zip
FROM tmp_demo_user d
JOIN users u ON u.email = d.email
WHERE NOT EXISTS (SELECT 1 FROM user_profiles p WHERE p.user_id = u.id);

INSERT INTO reviewer_profiles (user_id, max_papers, available)
SELECT u.id, 5, TRUE
FROM tmp_demo_user d
JOIN users u ON u.email = d.email
WHERE d.role = 'REVIEWER'
  AND NOT EXISTS (SELECT 1 FROM reviewer_profiles p WHERE p.user_id = u.id);

-- ---------- 1. 评审关键词 ----------
CREATE TEMP TABLE tmp_demo_reviewer_kw (
    email    VARCHAR(255),
    keyword_zh VARCHAR(100),
    keyword_en VARCHAR(100)
);

INSERT INTO tmp_demo_reviewer_kw VALUES
('reviewer01@demo.confhub.local', '数据库', 'database'),
('reviewer01@demo.confhub.local', '查询优化', 'query optimization'),
('reviewer01@demo.confhub.local', '分布式系统', 'distributed systems'),
('reviewer02@demo.confhub.local', '数据库', 'database'),
('reviewer02@demo.confhub.local', '大数据', 'big data'),
('reviewer02@demo.confhub.local', '数据挖掘', 'data mining'),
('reviewer03@demo.confhub.local', '数据库', 'database'),
('reviewer03@demo.confhub.local', '分布式系统', 'distributed systems'),
('reviewer03@demo.confhub.local', '机器学习', 'machine learning'),
('reviewer04@demo.confhub.local', '查询优化', 'query optimization'),
('reviewer04@demo.confhub.local', '大数据', 'big data'),
('reviewer04@demo.confhub.local', '软件测试', 'software testing'),
('reviewer05@demo.confhub.local', '机器学习', 'machine learning'),
('reviewer05@demo.confhub.local', '知识图谱', 'knowledge graph'),
('reviewer05@demo.confhub.local', '数据挖掘', 'data mining'),
('reviewer06@demo.confhub.local', '机器学习', 'machine learning'),
('reviewer06@demo.confhub.local', '自然语言处理', 'natural language processing'),
('reviewer06@demo.confhub.local', '数据挖掘', 'data mining'),
('reviewer07@demo.confhub.local', '知识图谱', 'knowledge graph'),
('reviewer07@demo.confhub.local', '自然语言处理', 'natural language processing'),
('reviewer07@demo.confhub.local', '数据库', 'database'),
('reviewer08@demo.confhub.local', '软件测试', 'software testing'),
('reviewer08@demo.confhub.local', '程序分析', 'program analysis'),
('reviewer08@demo.confhub.local', '网络安全', 'cybersecurity'),
('reviewer09@demo.confhub.local', '程序分析', 'program analysis'),
('reviewer09@demo.confhub.local', '系统安全', 'system security'),
('reviewer09@demo.confhub.local', '网络安全', 'cybersecurity'),
('reviewer10@demo.confhub.local', '软件测试', 'software testing'),
('reviewer10@demo.confhub.local', '系统安全', 'system security'),
('reviewer10@demo.confhub.local', '大数据', 'big data');

INSERT INTO reviewer_keywords (reviewer_id, keyword_zh, keyword_en)
SELECT u.id, d.keyword_zh, d.keyword_en
FROM tmp_demo_reviewer_kw d
JOIN users u ON u.email = d.email
WHERE NOT EXISTS (
    SELECT 1 FROM reviewer_keywords k
    WHERE k.reviewer_id = u.id AND lower(k.keyword_zh) = lower(d.keyword_zh)
);

-- ---------- 2. 论文主表（先全部 DRAFT） ----------
CREATE TEMP TABLE tmp_demo_paper (
    paper_no        VARCHAR(30),
    submitter_email VARCHAR(255),
    type_code       VARCHAR(30),
    title_zh        VARCHAR(500),
    title_en        VARCHAR(500),
    target_status   VARCHAR(30)
);

INSERT INTO tmp_demo_paper VALUES
('CF-2026-D01', 'author01@demo.confhub.local', 'RESEARCH',
 '基于学习索引的分布式查询优化', 'Learned Index Based Distributed Query Optimization', 'UNDER_REVIEW'),
('CF-2026-D02', 'author02@demo.confhub.local', 'RESEARCH',
 '面向云原生数据库的自适应事务调度', 'Adaptive Transaction Scheduling for Cloud-Native Databases', 'REVIEW_RETURNED'),
('CF-2026-D03', 'author03@demo.confhub.local', 'APPLICATION',
 '大规模数据湖上的增量视图维护', 'Incremental View Maintenance over Large-Scale Data Lakes', 'ACCEPTED'),
('CF-2026-D04', 'author01@demo.confhub.local', 'RESEARCH',
 '高并发场景下的多版本并发控制优化', 'Optimizing Multi-Version Concurrency Control under High Contention', 'REJECTED'),
('CF-2026-D05', 'author02@demo.confhub.local', 'APPLICATION',
 '基于图神经网络的数据血缘分析', 'Data Lineage Analysis with Graph Neural Networks', 'SUBMITTED'),
('CF-2026-D06', 'author03@demo.confhub.local', 'RESEARCH',
 '流式计算中的乱序数据处理', 'Out-of-Order Data Processing in Stream Computing', 'UNDER_REVIEW'),
('CF-2026-D07', 'author01@demo.confhub.local', 'REVIEW',
 '分布式数据库副本一致性研究', 'Consistency of Replicas in Distributed Databases', 'DRAFT'),
('CF-2026-D08', 'author02@demo.confhub.local', 'APPLICATION',
 '面向垂直领域的知识图谱补全', 'Domain-Specific Knowledge Graph Completion', 'ACCEPTED'),
('CF-2026-D09', 'author03@demo.confhub.local', 'RESEARCH',
 '大模型指令微调的数据选择方法', 'Data Selection for Instruction Tuning of Large Language Models', 'REVIEW_RETURNED'),
('CF-2026-D10', 'author01@demo.confhub.local', 'APPLICATION',
 '多模态推荐系统中的跨域迁移', 'Cross-Domain Transfer in Multimodal Recommendation', 'SUBMITTED'),
('CF-2026-D11', 'author02@demo.confhub.local', 'RESEARCH',
 '基于对比学习的少样本图像分类', 'Few-Shot Image Classification with Contrastive Learning', 'UNDER_REVIEW'),
('CF-2026-D12', 'author03@demo.confhub.local', 'APPLICATION',
 '图注意力网络在分子性质预测中的应用', 'Graph Attention Networks for Molecular Property Prediction', 'REJECTED'),
('CF-2026-D13', 'author01@demo.confhub.local', 'APPLICATION',
 '面向长文本的检索增强生成', 'Retrieval-Augmented Generation for Long Documents', 'FINAL_SUBMITTED'),
('CF-2026-D14', 'author02@demo.confhub.local', 'RESEARCH',
 '强化学习驱动的自动机器学习', 'Reinforcement Learning for Automated Machine Learning', 'DRAFT'),
('CF-2026-D15', 'author03@demo.confhub.local', 'RESEARCH',
 '基于符号执行的智能合约漏洞检测', 'Smart Contract Vulnerability Detection via Symbolic Execution', 'ACCEPTED'),
('CF-2026-D16', 'author01@demo.confhub.local', 'APPLICATION',
 '微服务架构下的故障根因定位', 'Root Cause Localization in Microservice Architectures', 'REVIEW_RETURNED'),
('CF-2026-D17', 'author02@demo.confhub.local', 'RESEARCH',
 '深度学习模型的对抗样本防御', 'Adversarial Example Defense for Deep Learning Models', 'SUBMITTED'),
('CF-2026-D18', 'author03@demo.confhub.local', 'RESEARCH',
 '代码克隆检测的语义表示学习', 'Semantic Representation Learning for Code Clone Detection', 'UNDER_REVIEW'),
('CF-2026-D19', 'author01@demo.confhub.local', 'REVIEW',
 '面向开源社区的缺陷预测', 'Defect Prediction for Open Source Communities', 'REVIEW_RETURNED'),
('CF-2026-D20', 'author02@demo.confhub.local', 'APPLICATION',
 '持续集成中的测试用例优先级排序', 'Test Case Prioritization in Continuous Integration', 'REJECTED');

INSERT INTO papers (paper_no, submitter_id, type_code, title_zh, title_en,
                    abstract_zh, abstract_en, status, created_at, updated_at)
SELECT d.paper_no,
       u.id,
       d.type_code,
       d.title_zh,
       d.title_en,
       '本文围绕“' || d.title_zh || '”展开研究，分析现有方法的不足，提出改进方案，并通过实验验证其有效性。',
       'This paper studies ' || d.title_en || ', analyzes the limitations of existing approaches, proposes an improved method, and validates it experimentally.',
       'DRAFT',
       timestamp '2026-06-01 09:00:00'
           + (cast(right(d.paper_no, 2) as int) * interval '6 days'),
       timestamp '2026-06-01 09:00:00'
           + (cast(right(d.paper_no, 2) as int) * interval '6 days')
FROM tmp_demo_paper d
JOIN users u ON u.email = d.submitter_email
WHERE NOT EXISTS (SELECT 1 FROM papers p WHERE p.paper_no = d.paper_no);

-- ---------- 3. 作者与署名单位 ----------
-- 第一作者 = 投稿人，通讯作者
INSERT INTO paper_authors (paper_id, seq_no, name, email,
                           is_co_first, is_corresponding, corresponding_order)
SELECT p.id, 1, coalesce(up.real_name, u.email), u.email, FALSE, TRUE, 1
FROM papers p
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
JOIN users u ON u.id = p.submitter_id
LEFT JOIN user_profiles up ON up.user_id = u.id
WHERE NOT EXISTS (
    SELECT 1 FROM paper_authors a WHERE a.paper_id = p.id AND a.seq_no = 1
);

CREATE TEMP TABLE tmp_demo_coauthor (
    paper_no VARCHAR(30),
    name     VARCHAR(100),
    unit     VARCHAR(200),
    zip      VARCHAR(20)
);

INSERT INTO tmp_demo_coauthor VALUES
('CF-2026-D01', '陈晨', '南京大学', '210023'),
('CF-2026-D02', '周婷', '西安交通大学', '710049'),
('CF-2026-D03', '徐鹏', '哈尔滨工业大学', '150001'),
('CF-2026-D04', '孙悦', '中山大学', '510275'),
('CF-2026-D05', '王建国', '清华大学', '100084'),
('CF-2026-D06', '李明', '北京大学', '100871'),
('CF-2026-D07', '张华', '浙江大学', '310027'),
('CF-2026-D08', '刘芳', '上海交通大学', '200240'),
('CF-2026-D09', '杨帆', '中国科学技术大学', '230026'),
('CF-2026-D10', '赵磊', '华中科技大学', '430074'),
('CF-2026-D11', '陈晨', '南京大学', '210023'),
('CF-2026-D12', '周婷', '西安交通大学', '710049'),
('CF-2026-D13', '徐鹏', '哈尔滨工业大学', '150001'),
('CF-2026-D14', '孙悦', '中山大学', '510275'),
('CF-2026-D15', '王建国', '清华大学', '100084'),
('CF-2026-D16', '李明', '北京大学', '100871'),
('CF-2026-D17', '张华', '浙江大学', '310027'),
('CF-2026-D18', '刘芳', '上海交通大学', '200240'),
('CF-2026-D19', '杨帆', '中国科学技术大学', '230026'),
('CF-2026-D20', '赵磊', '华中科技大学', '430074');

INSERT INTO paper_authors (paper_id, seq_no, name, email,
                           is_co_first, is_corresponding, corresponding_order)
SELECT p.id, 2, c.name, NULL, FALSE, FALSE, NULL
FROM papers p
JOIN tmp_demo_coauthor c ON c.paper_no = p.paper_no
WHERE NOT EXISTS (
    SELECT 1 FROM paper_authors a WHERE a.paper_id = p.id AND a.seq_no = 2
);

-- 第一作者单位取投稿人资料
INSERT INTO author_affiliations (paper_author_id, seq_no, affiliation_name, postal_code)
SELECT a.id, 1, coalesce(up.work_unit, '未知单位'), up.postal_code
FROM paper_authors a
JOIN papers p ON p.id = a.paper_id
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
JOIN users u ON u.id = p.submitter_id
LEFT JOIN user_profiles up ON up.user_id = u.id
WHERE a.seq_no = 1
  AND NOT EXISTS (
      SELECT 1 FROM author_affiliations af WHERE af.paper_author_id = a.id AND af.seq_no = 1
  );

-- 第二作者单位取协作者表
INSERT INTO author_affiliations (paper_author_id, seq_no, affiliation_name, postal_code)
SELECT a.id, 1, c.unit, c.zip
FROM paper_authors a
JOIN papers p ON p.id = a.paper_id
JOIN tmp_demo_coauthor c ON c.paper_no = p.paper_no
WHERE a.seq_no = 2
  AND NOT EXISTS (
      SELECT 1 FROM author_affiliations af WHERE af.paper_author_id = a.id AND af.seq_no = 1
  );

-- ---------- 4. 关键词（按论文编号分到三个主题组，每组 4 个中英文关键词） ----------
INSERT INTO paper_keywords (paper_id, seq_no, keyword_zh, keyword_en)
SELECT p.id, k.seq_no, k.keyword_zh, k.keyword_en
FROM papers p
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
JOIN (
    VALUES
    (1, 1, '数据库', 'database'),
    (1, 2, '查询优化', 'query optimization'),
    (1, 3, '分布式系统', 'distributed systems'),
    (1, 4, '大数据', 'big data'),
    (2, 1, '机器学习', 'machine learning'),
    (2, 2, '知识图谱', 'knowledge graph'),
    (2, 3, '数据挖掘', 'data mining'),
    (2, 4, '自然语言处理', 'natural language processing'),
    (3, 1, '软件测试', 'software testing'),
    (3, 2, '程序分析', 'program analysis'),
    (3, 3, '网络安全', 'cybersecurity'),
    (3, 4, '系统安全', 'system security')
) AS k(grp, seq_no, keyword_zh, keyword_en)
  ON k.grp = CASE
      WHEN cast(right(d.paper_no, 2) as int) <= 7 THEN 1
      WHEN cast(right(d.paper_no, 2) as int) <= 14 THEN 2
      ELSE 3
  END
WHERE NOT EXISTS (
    SELECT 1 FROM paper_keywords pk
    WHERE pk.paper_id = p.id AND pk.seq_no = k.seq_no
);

-- ---------- 5. 正文文件（草稿除外；全部指向共享演示 PDF） ----------
INSERT INTO paper_files (paper_id, file_type, original_name, stored_path,
                         mime_type, size_bytes)
SELECT p.id, 'MAIN', 'ConfHub-Demo-Paper.pdf', 'papers/demo/sample-paper.pdf',
       'application/pdf', 855
FROM papers p
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
WHERE d.target_status <> 'DRAFT'
  AND NOT EXISTS (
      SELECT 1 FROM paper_files f WHERE f.paper_id = p.id AND f.file_type = 'MAIN'
  );

-- ---------- 6. DRAFT → SUBMITTED（触发 validate_paper_submission） ----------
UPDATE papers p
SET status = 'SUBMITTED',
    submitted_at = p.created_at + interval '1 day',
    updated_at = p.created_at + interval '1 day'
FROM tmp_demo_paper d
WHERE p.paper_no = d.paper_no
  AND d.target_status <> 'DRAFT'
  AND p.status = 'DRAFT';

-- ---------- 7. 推进到目标状态 ----------
UPDATE papers p
SET status = d.target_status,
    decision = CASE
        WHEN d.target_status IN ('ACCEPTED', 'FINAL_SUBMITTED') THEN 'ACCEPTED'
        WHEN d.target_status = 'REJECTED' THEN 'REJECTED'
        ELSE p.decision
    END,
    decision_comment = CASE
        WHEN d.target_status IN ('ACCEPTED', 'FINAL_SUBMITTED') THEN '评审意见总体正面，建议录用。'
        WHEN d.target_status = 'REJECTED' THEN '创新性和实验充分性不足，建议不录用。'
        ELSE p.decision_comment
    END,
    decided_at = CASE
        WHEN d.target_status IN ('ACCEPTED', 'REJECTED', 'FINAL_SUBMITTED')
            THEN p.submitted_at + interval '45 days'
        ELSE p.decided_at
    END,
    decided_by = CASE
        WHEN d.target_status IN ('ACCEPTED', 'REJECTED', 'FINAL_SUBMITTED')
            THEN (SELECT id FROM users WHERE email = 'admin@confhub.local')
        ELSE p.decided_by
    END,
    final_file_name = CASE
        WHEN d.target_status = 'FINAL_SUBMITTED' THEN 'ConfHub-Demo-Paper.pdf'
        ELSE p.final_file_name
    END,
    final_file_path = CASE
        WHEN d.target_status = 'FINAL_SUBMITTED' THEN 'papers/demo/sample-paper.pdf'
        ELSE p.final_file_path
    END,
    final_submitted_at = CASE
        WHEN d.target_status = 'FINAL_SUBMITTED' THEN p.submitted_at + interval '60 days'
        ELSE p.final_submitted_at
    END,
    updated_at = p.submitted_at + interval '45 days'
FROM tmp_demo_paper d
WHERE p.paper_no = d.paper_no
  AND d.target_status <> 'DRAFT'
  AND p.status <> d.target_status;

-- ---------- 8. 评审轮次 ----------
INSERT INTO review_rounds (paper_id, round_no, status, required_reviewers,
                           published_by, published_at)
SELECT p.id, 1,
       CASE WHEN p.status = 'UNDER_REVIEW' THEN 'PUBLISHED' ELSE 'COMPLETED' END,
       2,
       (SELECT id FROM users WHERE email = 'admin@confhub.local'),
       p.submitted_at + interval '1 day'
FROM papers p
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
WHERE d.target_status IN ('UNDER_REVIEW', 'REVIEW_RETURNED', 'ACCEPTED', 'REJECTED', 'FINAL_SUBMITTED')
  AND NOT EXISTS (
      SELECT 1 FROM review_rounds r WHERE r.paper_id = p.id AND r.round_no = 1
  );

-- ---------- 9. 评审分配 ----------
CREATE TEMP TABLE tmp_demo_assignment (
    paper_no       VARCHAR(30),
    reviewer_email VARCHAR(255),
    status         VARCHAR(20)
);

INSERT INTO tmp_demo_assignment VALUES
('CF-2026-D01', 'reviewer01@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D01', 'reviewer02@demo.confhub.local', 'ASSIGNED'),
('CF-2026-D02', 'reviewer03@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D02', 'reviewer04@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D03', 'reviewer01@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D03', 'reviewer03@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D04', 'reviewer02@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D04', 'reviewer05@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D06', 'reviewer06@demo.confhub.local', 'ASSIGNED'),
('CF-2026-D06', 'reviewer07@demo.confhub.local', 'ASSIGNED'),
('CF-2026-D08', 'reviewer05@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D08', 'reviewer06@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D09', 'reviewer01@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D09', 'reviewer05@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D11', 'reviewer07@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D11', 'reviewer08@demo.confhub.local', 'ASSIGNED'),
('CF-2026-D12', 'reviewer09@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D12', 'reviewer10@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D13', 'reviewer03@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D13', 'reviewer06@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D15', 'reviewer08@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D15', 'reviewer09@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D16', 'reviewer10@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D16', 'reviewer08@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D18', 'reviewer09@demo.confhub.local', 'ASSIGNED'),
('CF-2026-D18', 'reviewer04@demo.confhub.local', 'ASSIGNED'),
('CF-2026-D19', 'reviewer07@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D19', 'reviewer10@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D20', 'reviewer02@demo.confhub.local', 'SUBMITTED'),
('CF-2026-D20', 'reviewer04@demo.confhub.local', 'SUBMITTED');

INSERT INTO review_assignments (round_id, reviewer_id, assigned_by, assigned_at,
                                status, is_auto)
SELECT r.id, u.id,
       (SELECT id FROM users WHERE email = 'admin@confhub.local'),
       p.submitted_at + interval '2 days',
       a.status, FALSE
FROM tmp_demo_assignment a
JOIN papers p ON p.paper_no = a.paper_no
JOIN review_rounds r ON r.paper_id = p.id AND r.round_no = 1
JOIN users u ON u.email = a.reviewer_email
WHERE NOT EXISTS (
    SELECT 1 FROM review_assignments x
    WHERE x.round_id = r.id AND x.reviewer_id = u.id
);

-- ---------- 10. 评审意见 ----------
INSERT INTO reviews (assignment_id,
                     topic_conformity, topic_coverage, innovation, integrality,
                     literary_presentation, technical_depth,
                     presentation_english, overall_organization,
                     recommendation, comments, detail_quality,
                     detail_major_rewrite, detail_wrong_topic, detailed_comments,
                     submitted_at, updated_at)
SELECT a.id,
       CASE WHEN p.status = 'REJECTED' THEN 'MATCH_FAIR' ELSE 'MATCH_WELL' END,
       CASE WHEN p.status = 'REJECTED' THEN 'IMPORTANT_MISSING' ELSE 'COMPREHENSIVE' END,
       CASE WHEN p.status = 'REJECTED' THEN 'SLIGHTLY' ELSE 'SUFFICIENTLY' END,
       CASE WHEN p.status = 'REJECTED' THEN 'FAIR' ELSE 'GOOD' END,
       CASE WHEN p.status = 'REJECTED' THEN 'PARTIALLY_ACCESSIBLE' ELSE 'MOSTLY_ACCESSIBLE' END,
       CASE WHEN p.status = 'REJECTED' THEN 'NON_SPECIALIST' ELSE 'EXPERT_ONLY' END,
       CASE WHEN p.status = 'REJECTED' THEN 'NEEDS_IMPROVEMENT' ELSE 'SATISFACTORY' END,
       CASE WHEN p.status = 'REJECTED' THEN 'COULD_BE_IMPROVED' ELSE 'SATISFACTORY' END,
       CASE
           WHEN p.status = 'REJECTED' THEN
               CASE WHEN a.id % 2 = 0 THEN 'REJECT' ELSE 'WEAKLY_REJECT' END
           WHEN p.status IN ('ACCEPTED', 'FINAL_SUBMITTED') THEN
               CASE WHEN a.id % 2 = 0 THEN 'STRONGLY_ACCEPT' ELSE 'ACCEPT' END
           ELSE 'ACCEPT'
       END,
       CASE
           WHEN p.status = 'REJECTED' THEN '论文问题定义不够清晰，实验对比不足，难以支撑结论。'
           WHEN p.status IN ('ACCEPTED', 'FINAL_SUBMITTED') THEN '选题有意义，方法清晰，实验较充分，建议录用。'
           ELSE '论文有一定价值，但实验对比和写作仍需进一步完善。'
       END,
       p.status = 'REJECTED',
       p.status = 'REJECTED',
       p.status = 'REJECTED',
       CASE WHEN p.status = 'REJECTED'
            THEN '建议补充与最新基线的对比实验，并重写方法部分。' ELSE NULL END,
       p.submitted_at + interval '30 days',
       p.submitted_at + interval '30 days'
FROM review_assignments a
JOIN review_rounds r ON r.id = a.round_id
JOIN papers p ON p.id = r.paper_id
JOIN users ru ON ru.id = a.reviewer_id
JOIN tmp_demo_assignment da
  ON da.paper_no = p.paper_no AND da.reviewer_email = ru.email
WHERE a.status = 'SUBMITTED'
  AND NOT EXISTS (SELECT 1 FROM reviews v WHERE v.assignment_id = a.id);

-- ---------- 11. 论文状态历史 ----------
INSERT INTO paper_status_history (paper_id, from_status, to_status,
                                  changed_by, changed_at, remark)
SELECT p.id, NULL, 'SUBMITTED', p.submitter_id, p.submitted_at, '演示数据：提交送审'
FROM papers p
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
WHERE d.target_status <> 'DRAFT'
  AND NOT EXISTS (
      SELECT 1 FROM paper_status_history h
      WHERE h.paper_id = p.id AND h.to_status = 'SUBMITTED'
  );

INSERT INTO paper_status_history (paper_id, from_status, to_status,
                                  changed_by, changed_at, remark)
SELECT p.id, 'SUBMITTED', p.status, p.submitter_id,
       coalesce(p.decided_at, p.submitted_at + interval '20 days'),
       CASE p.status
           WHEN 'UNDER_REVIEW' THEN '演示数据：进入评审'
           WHEN 'REVIEW_RETURNED' THEN '演示数据：评审意见返回'
           WHEN 'ACCEPTED' THEN '演示数据：录用'
           WHEN 'REJECTED' THEN '演示数据：未录用'
           WHEN 'FINAL_SUBMITTED' THEN '演示数据：提交定稿'
       END
FROM papers p
JOIN tmp_demo_paper d ON d.paper_no = p.paper_no
WHERE d.target_status IN ('UNDER_REVIEW', 'REVIEW_RETURNED', 'ACCEPTED', 'REJECTED', 'FINAL_SUBMITTED')
  AND p.status <> 'SUBMITTED'
  AND NOT EXISTS (
      SELECT 1 FROM paper_status_history h
      WHERE h.paper_id = p.id AND h.to_status = p.status
  );

-- ---------- 12. 管理员提醒 ----------
INSERT INTO admin_alerts (alert_type, title, content, related_paper_id, is_read)
SELECT 'REVIEWER_SHORTAGE', '演示：评审进度提醒',
       '论文 CF-2026-D06 的两位评审专家尚未提交意见，请关注。',
       p.id, FALSE
FROM papers p
WHERE p.paper_no = 'CF-2026-D06'
  AND NOT EXISTS (SELECT 1 FROM admin_alerts a WHERE a.title = '演示：评审进度提醒');

INSERT INTO admin_alerts (alert_type, title, content, related_paper_id, is_read)
SELECT 'DECISION_PENDING', '演示：待处理决定',
       '论文 CF-2026-D02 的评审意见已返回，等待管理员决定。',
       p.id, TRUE
FROM papers p
WHERE p.paper_no = 'CF-2026-D02'
  AND NOT EXISTS (SELECT 1 FROM admin_alerts a WHERE a.title = '演示：待处理决定');

DROP TABLE tmp_demo_assignment;
DROP TABLE tmp_demo_coauthor;
DROP TABLE tmp_demo_paper;
DROP TABLE tmp_demo_reviewer_kw;
DROP TABLE tmp_demo_user;

COMMIT;
