-- =============================================================
-- ConfHub 学术会议管理系统 数据库结构
-- 目标数据库：openGauss 7.x（DBCOMPATIBILITY = PG）
-- 运行账号：confhub_app
-- 说明：本脚本面向空库执行；重复初始化请先运行 reset.sql
-- =============================================================

-- -------------------------------------------------------------
-- 1. 基础字典
-- -------------------------------------------------------------

-- 论文类型字典
CREATE TABLE paper_types (
    code          VARCHAR(30)  PRIMARY KEY,
    name_zh       VARCHAR(60)  NOT NULL,
    name_en       VARCHAR(120) NOT NULL,
    display_order INT          NOT NULL DEFAULT 0,
    active        BOOLEAN      NOT NULL DEFAULT TRUE
);

-- 论文状态字典
CREATE TABLE paper_statuses (
    code          VARCHAR(30) PRIMARY KEY,
    name_zh       VARCHAR(60) NOT NULL,
    display_order INT         NOT NULL DEFAULT 0
);

-- -------------------------------------------------------------
-- 2. 账号、角色与个人资料
-- -------------------------------------------------------------

-- 统一账号表：作者、评审专家、报告专家、管理员共用
CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email)
);

-- 一个账号可以有多个身份：管理员、作者、评审专家、报告专家
CREATE TABLE user_roles (
    user_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role    VARCHAR(20) NOT NULL,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role),
    CONSTRAINT ck_user_roles_role CHECK (role IN ('ADMIN', 'AUTHOR', 'REVIEWER', 'SPEAKER'))
);

-- 通用个人资料：作者与各类专家共用
CREATE TABLE user_profiles (
    user_id          BIGINT       PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    real_name        VARCHAR(100),
    name_pinyin      VARCHAR(200),
    gender           VARCHAR(10),
    education        VARCHAR(50),
    title            VARCHAR(100),
    phone            VARCHAR(30),
    work_unit        VARCHAR(200),     
    postal_code      VARCHAR(20),
    address          VARCHAR(300),
    personal_website VARCHAR(300),
    bio              TEXT,
    photo_path       VARCHAR(500),
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_user_profiles_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER'))
);

-- 评审专家扩展资料
CREATE TABLE reviewer_profiles (
    user_id    BIGINT    PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    max_papers INT       NOT NULL DEFAULT 5,
    available  BOOLEAN   NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_reviewer_max_papers CHECK (max_papers >= 0)
);

-- 评审专家可评审的中英文关键词
CREATE TABLE reviewer_keywords (
    id          BIGSERIAL    PRIMARY KEY,
    reviewer_id BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    keyword_zh  VARCHAR(100),
    keyword_en  VARCHAR(100),
    CONSTRAINT ck_reviewer_keyword_nonempty CHECK (keyword_zh IS NOT NULL OR keyword_en IS NOT NULL)
);

-- -------------------------------------------------------------
-- 3. 专家（会议主席、委员会成员、主题报告专家）
-- -------------------------------------------------------------

-- 主题报告专家会关联账号；主席/委员可以没有账号
CREATE TABLE experts (
    id              BIGSERIAL    PRIMARY KEY,
    user_id         BIGINT       UNIQUE REFERENCES users (id) ON DELETE SET NULL,
    expert_type     VARCHAR(20)  NOT NULL,
    name            VARCHAR(100) NOT NULL,
    gender          VARCHAR(10),
    work_unit       VARCHAR(200),
    address         VARCHAR(300),
    postal_code     VARCHAR(20),
    personal_website VARCHAR(300),
    bio             TEXT,
    photo_path      VARCHAR(500),
    display_order   INT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_experts_type CHECK (expert_type IN ('CHAIR', 'COMMITTEE', 'KEYNOTE')),
    CONSTRAINT ck_experts_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER'))
);

-- -------------------------------------------------------------
-- 4. 会议动态内容
-- -------------------------------------------------------------

-- 会议基本信息
CREATE TABLE conference_info (
    id            INT          PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    introduction  TEXT,
    cfp_text      TEXT,
    venue         VARCHAR(300),
    contact_email VARCHAR(255),
    contact_phone VARCHAR(30),
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_conference_info_single_row CHECK (id = 1)
);

-- 会议重要日期（投稿截止、录用通知、定稿提交、会议时间段等）
CREATE TABLE important_dates (
    id            BIGSERIAL    PRIMARY KEY,
    code          VARCHAR(50)  NOT NULL UNIQUE,
    title         VARCHAR(100) NOT NULL,
    start_at      TIMESTAMP,
    end_at        TIMESTAMP,
    display_order INT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_important_dates_period CHECK (end_at IS NULL OR start_at IS NULL OR end_at >= start_at)
);

-- 会议资料下载
CREATE TABLE materials (
    id            BIGSERIAL    PRIMARY KEY,
    title         VARCHAR(200) NOT NULL,
    description   TEXT,
    file_name     VARCHAR(255) NOT NULL,
    stored_path   VARCHAR(500) NOT NULL,
    file_size     BIGINT       NOT NULL,
    uploaded_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    display_order INT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_materials_size CHECK (file_size >= 0)
);

-- 通知：首页紧急通知与重要通知列表共用
CREATE TABLE notices (
    id          BIGSERIAL    PRIMARY KEY,
    title       VARCHAR(300) NOT NULL,
    content     TEXT,
    publisher   VARCHAR(200),
    is_urgent   BOOLEAN      NOT NULL DEFAULT FALSE,
    valid_from  TIMESTAMP,
    valid_until TIMESTAMP,
    pdf_name    VARCHAR(255),
    pdf_path    VARCHAR(500),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_notices_period CHECK (valid_until IS NULL OR valid_from IS NULL OR valid_until >= valid_from)
);

-- 主办单位与协办单位
CREATE TABLE organizers (
    id             BIGSERIAL    PRIMARY KEY,
    name           VARCHAR(200) NOT NULL,
    organizer_type VARCHAR(20)  NOT NULL,
    logo_path      VARCHAR(500),
    website_url    VARCHAR(500),
    display_order  INT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_organizers_type CHECK (organizer_type IN ('HOST', 'CO_ORGANIZER'))
);

-- 专题
CREATE TABLE topics (
    id            BIGSERIAL    PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    report_count  INT          NOT NULL DEFAULT 0,
    display_order INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_topics_report_count CHECK (report_count >= 0)
);

-- 主题报告 / 专题报告
CREATE TABLE reports (
    id            BIGSERIAL    PRIMARY KEY,
    topic_id      BIGINT       REFERENCES topics (id) ON DELETE SET NULL,
    expert_id     BIGINT       REFERENCES experts (id) ON DELETE RESTRICT,
    title         VARCHAR(300) NOT NULL,
    summary       TEXT,
    report_type   VARCHAR(20)  NOT NULL DEFAULT 'KEYNOTE',
    ppt_name      VARCHAR(255),
    ppt_path      VARCHAR(500),
    start_at      TIMESTAMP,
    end_at        TIMESTAMP,
    location      VARCHAR(200),
    display_order INT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_reports_type CHECK (report_type IN ('KEYNOTE', 'SESSION')),
    CONSTRAINT ck_reports_period CHECK (end_at IS NULL OR start_at IS NULL OR end_at >= start_at)
);

-- 会议日程（含会议地点、住宿安排）
CREATE TABLE schedule_items (
    id            BIGSERIAL    PRIMARY KEY,
    item_date     DATE         NOT NULL,
    start_time    TIME,
    end_time      TIME,
    title         VARCHAR(300) NOT NULL,
    item_type     VARCHAR(30)  NOT NULL DEFAULT 'SESSION',
    location      VARCHAR(200),
    description   TEXT,
    display_order INT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_schedule_items_type CHECK (item_type IN ('SESSION', 'ACCOMMODATION', 'OTHER'))
);

-- -------------------------------------------------------------
-- 5. 论文投稿
-- -------------------------------------------------------------

CREATE TABLE papers (
    id               BIGSERIAL    PRIMARY KEY,
    paper_no         VARCHAR(30)  NOT NULL UNIQUE,
    submitter_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    type_code        VARCHAR(30)  NOT NULL REFERENCES paper_types (code),
    -- 草稿允许标题/摘要为空；提交时由 validate_paper_submission 校验
    title_zh         VARCHAR(500),
    title_en         VARCHAR(500),
    abstract_zh      TEXT,
    abstract_en      TEXT,
    status           VARCHAR(30)  NOT NULL DEFAULT 'DRAFT' REFERENCES paper_statuses (code),
    submitted_at     TIMESTAMP,
    final_file_name  VARCHAR(255),
    final_file_path  VARCHAR(500),
    final_submitted_at TIMESTAMP,
    decision         VARCHAR(20),
    decision_comment TEXT,
    decided_at       TIMESTAMP,
    decided_by       BIGINT       REFERENCES users (id) ON DELETE SET NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_papers_decision CHECK (decision IN ('ACCEPTED', 'REJECTED'))
);

-- 论文作者：顺序、并列一作、通讯作者次序
CREATE TABLE paper_authors (
    id                  BIGSERIAL    PRIMARY KEY,
    paper_id            BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    seq_no              INT          NOT NULL,
    name                VARCHAR(100) NOT NULL,
    name_pinyin         VARCHAR(200),
    email               VARCHAR(255),
    is_co_first         BOOLEAN      NOT NULL DEFAULT FALSE,
    is_corresponding    BOOLEAN      NOT NULL DEFAULT FALSE,
    corresponding_order INT,
    CONSTRAINT uk_paper_authors_seq UNIQUE (paper_id, seq_no),
    CONSTRAINT ck_paper_authors_seq CHECK (seq_no >= 1),
    CONSTRAINT ck_paper_authors_corresponding CHECK (
        (is_corresponding = TRUE AND corresponding_order IS NOT NULL AND corresponding_order >= 1 AND email IS NOT NULL)
        OR (is_corresponding = FALSE AND corresponding_order IS NULL)
    )
);

-- 一位作者可以有多个署名单位
CREATE TABLE author_affiliations (
    id                BIGSERIAL    PRIMARY KEY,
    paper_author_id   BIGINT       NOT NULL REFERENCES paper_authors (id) ON DELETE CASCADE,
    seq_no            INT          NOT NULL DEFAULT 1,
    affiliation_name  VARCHAR(300) NOT NULL,
    postal_code       VARCHAR(20),
    CONSTRAINT uk_author_affiliations_seq UNIQUE (paper_author_id, seq_no),
    CONSTRAINT ck_author_affiliations_seq CHECK (seq_no >= 1)
);

-- 论文关键词：3-5 个；草稿可只填一种，提交时触发器要求每个关键词中英文都非空
CREATE TABLE paper_keywords (
    id         BIGSERIAL    PRIMARY KEY,
    paper_id   BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    seq_no     INT          NOT NULL,
    keyword_zh VARCHAR(100),
    keyword_en VARCHAR(100),
    CONSTRAINT uk_paper_keywords_seq UNIQUE (paper_id, seq_no),
    CONSTRAINT ck_paper_keywords_seq CHECK (seq_no BETWEEN 1 AND 5),
    CONSTRAINT ck_paper_keywords_nonempty CHECK (keyword_zh IS NOT NULL OR keyword_en IS NOT NULL)
);

-- 论文正文与补充文件
CREATE TABLE paper_files (
    id            BIGSERIAL    PRIMARY KEY,
    paper_id      BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    file_type     VARCHAR(20)  NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_path   VARCHAR(500) NOT NULL,
    mime_type     VARCHAR(100),
    size_bytes    BIGINT       NOT NULL,
    uploaded_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_paper_files_type CHECK (file_type IN ('MAIN', 'SUPPLEMENT')),
    CONSTRAINT ck_paper_files_size CHECK (size_bytes > 0 AND size_bytes <= 10485760)
);

-- 论文状态变更历史
CREATE TABLE paper_status_history (
    id          BIGSERIAL   PRIMARY KEY,
    paper_id    BIGINT      NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    from_status VARCHAR(30) REFERENCES paper_statuses (code),
    to_status   VARCHAR(30) NOT NULL REFERENCES paper_statuses (code),
    changed_by  BIGINT      REFERENCES users (id) ON DELETE SET NULL,
    changed_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark      VARCHAR(500)
);

-- -------------------------------------------------------------
-- 6. 评审流程
-- -------------------------------------------------------------

-- 每篇论文的评审轮次，管理员发布评审方案
CREATE TABLE review_rounds (
    id           BIGSERIAL   PRIMARY KEY,
    paper_id     BIGINT      NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    round_no     INT         NOT NULL DEFAULT 1,
    status       VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    required_reviewers INT   NOT NULL DEFAULT 2,
    published_by BIGINT      REFERENCES users (id) ON DELETE SET NULL,
    published_at TIMESTAMP,
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_rounds UNIQUE (paper_id, round_no),
    CONSTRAINT ck_review_rounds_no CHECK (round_no >= 1),
    CONSTRAINT ck_review_rounds_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'COMPLETED')),
    CONSTRAINT ck_review_rounds_required CHECK (required_reviewers BETWEEN 1 AND 5)
);

-- 专家-论文分配关系
CREATE TABLE review_assignments (
    id          BIGSERIAL   PRIMARY KEY,
    round_id    BIGINT      NOT NULL REFERENCES review_rounds (id) ON DELETE CASCADE,
    reviewer_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    assigned_by BIGINT      REFERENCES users (id) ON DELETE SET NULL,
    assigned_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status      VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    is_auto     BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_review_assignments UNIQUE (round_id, reviewer_id),
    CONSTRAINT ck_review_assignments_status CHECK (status IN ('ASSIGNED', 'SUBMITTED', 'DECLINED'))
);

-- 评审表：结构化字段，便于数据库课程展示
CREATE TABLE reviews (
    id                     BIGSERIAL   PRIMARY KEY,
    assignment_id          BIGINT      NOT NULL UNIQUE REFERENCES review_assignments (id) ON DELETE CASCADE,
    topic_conformity       VARCHAR(20) NOT NULL,
    topic_coverage         VARCHAR(30) NOT NULL,
    innovation             VARCHAR(20) NOT NULL,
    integrality            VARCHAR(20) NOT NULL,
    literary_presentation  VARCHAR(30) NOT NULL,
    technical_depth        VARCHAR(40) NOT NULL,
    presentation_english   VARCHAR(20) NOT NULL,
    overall_organization   VARCHAR(20) NOT NULL,
    recommendation         VARCHAR(30) NOT NULL,
    comments               TEXT,
    detail_quality         BOOLEAN     NOT NULL DEFAULT FALSE,
    detail_major_rewrite   BOOLEAN     NOT NULL DEFAULT FALSE,
    detail_wrong_topic     BOOLEAN     NOT NULL DEFAULT FALSE,
    detailed_comments      TEXT,
    submitted_at           TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_reviews_topic_conformity CHECK (topic_conformity IN ('MATCH_WELL', 'MATCH_FAIR', 'MATCH_POOR')),
    CONSTRAINT ck_reviews_topic_coverage CHECK (topic_coverage IN ('COMPREHENSIVE', 'IMPORTANT_MISSING', 'PARTS_OVERSTRESSED')),
    CONSTRAINT ck_reviews_innovation CHECK (innovation IN ('HIGHLY', 'SUFFICIENTLY', 'SLIGHTLY', 'NOT_NOVEL')),
    CONSTRAINT ck_reviews_integrality CHECK (integrality IN ('POOR', 'FAIR', 'GOOD', 'OUTSTANDING')),
    CONSTRAINT ck_reviews_literary CHECK (literary_presentation IN ('TOTALLY_ACCESSIBLE', 'MOSTLY_ACCESSIBLE', 'PARTIALLY_ACCESSIBLE', 'INACCESSIBLE')),
    CONSTRAINT ck_reviews_technical_depth CHECK (technical_depth IN ('SUPERFICIAL', 'NON_SPECIALIST', 'GENERALLY_KNOWLEDGEABLE', 'EXPERT_ONLY')),
    CONSTRAINT ck_reviews_presentation_english CHECK (presentation_english IN ('SATISFACTORY', 'NEEDS_IMPROVEMENT', 'POOR')),
    CONSTRAINT ck_reviews_overall_organization CHECK (overall_organization IN ('SATISFACTORY', 'COULD_BE_IMPROVED', 'POOR')),
    CONSTRAINT ck_reviews_recommendation CHECK (recommendation IN ('STRONGLY_ACCEPT', 'ACCEPT', 'WEAKLY_ACCEPT', 'STRONGLY_REJECT', 'REJECT', 'WEAKLY_REJECT'))
);

-- 管理员提醒：专家不足、待处理事项等
CREATE TABLE admin_alerts (
    id                BIGSERIAL    PRIMARY KEY,
    alert_type        VARCHAR(50)  NOT NULL,
    title             VARCHAR(300) NOT NULL,
    content           TEXT,
    related_paper_id  BIGINT       REFERENCES papers (id) ON DELETE CASCADE,
    is_read           BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 审稿人竞标：软偏好，参与分配评分
CREATE TABLE review_bids (
    id          BIGSERIAL    PRIMARY KEY,
    paper_id    BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    reviewer_id BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    preference  VARCHAR(20)  NOT NULL,
    note        VARCHAR(500),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_bids UNIQUE (paper_id, reviewer_id),
    CONSTRAINT ck_review_bids_preference CHECK
        (preference IN ('EAGER', 'WILLING', 'NEUTRAL', 'RELUCTANT'))
);

-- 正式 COI：硬排除，需要原因
CREATE TABLE review_conflicts (
    id          BIGSERIAL    PRIMARY KEY,
    paper_id    BIGINT       NOT NULL REFERENCES papers (id) ON DELETE CASCADE,
    reviewer_id BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reason      VARCHAR(500) NOT NULL,
    declared_by BIGINT       REFERENCES users (id) ON DELETE SET NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_conflicts UNIQUE (paper_id, reviewer_id)
);

-- -------------------------------------------------------------
-- 7. 辅助功能
-- -------------------------------------------------------------

-- 站内通知：业务事件写通知，未读/已读
CREATE TABLE notifications (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type         VARCHAR(50)  NOT NULL,
    title        VARCHAR(300) NOT NULL,
    content      TEXT,
    related_type VARCHAR(30),
    related_id   BIGINT,
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at      TIMESTAMP,
    CONSTRAINT ck_notifications_type CHECK (type IN (
        'PAPER_SUBMITTED', 'REVIEW_ASSIGNED', 'REVIEW_SUBMITTED',
        'REVIEW_RETURNED', 'REVISION_REQUESTED', 'DECISION', 'ROUND_PUBLISHED'))
);

-- 模拟邮件发件箱：注册密码、专家开户、评审通知等
-- 定时自动分配策略（单行配置）
CREATE TABLE auto_assignment_policy (
    id                 INT       PRIMARY KEY,
    enabled            BOOLEAN   NOT NULL DEFAULT FALSE,
    interval_minutes   INT       NOT NULL DEFAULT 30,
    required_reviewers INT       NOT NULL DEFAULT 2,
    auto_publish       BOOLEAN   NOT NULL DEFAULT FALSE,
    last_run_at        TIMESTAMP,
    updated_by         BIGINT    REFERENCES users (id) ON DELETE SET NULL,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_auto_assignment_policy_single CHECK (id = 1),
    CONSTRAINT ck_auto_assignment_interval CHECK (interval_minutes BETWEEN 1 AND 10080),
    CONSTRAINT ck_auto_assignment_required CHECK (required_reviewers BETWEEN 1 AND 5)
);

CREATE TABLE mail_outbox (
    id              BIGSERIAL    PRIMARY KEY,
    to_email        VARCHAR(255) NOT NULL,
    subject         VARCHAR(500) NOT NULL,
    content         TEXT         NOT NULL,
    mail_type       VARCHAR(30)  NOT NULL,
    related_user_id BIGINT       REFERENCES users (id) ON DELETE SET NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'SIMULATED',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_mail_outbox_status CHECK (status IN ('SIMULATED', 'SENT', 'FAILED'))
);

-- 参会人员报名（加分扩展）
CREATE TABLE attendee_registrations (
    id            BIGSERIAL    PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    phone         VARCHAR(30),
    work_unit     VARCHAR(300),
    postal_code   VARCHAR(20),
    attendee_type VARCHAR(30)  NOT NULL DEFAULT 'GENERAL',
    remark        VARCHAR(500),
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_attendee_registrations_email UNIQUE (email),
    CONSTRAINT ck_attendee_registrations_type CHECK (attendee_type IN ('GENERAL', 'STUDENT', 'AUTHOR', 'EXPERT'))
);

-- 操作审计日志（加分扩展）
CREATE TABLE audit_logs (
    id          BIGSERIAL   PRIMARY KEY,
    user_id     BIGINT      REFERENCES users (id) ON DELETE SET NULL,
    action      VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id   VARCHAR(50),
    detail      TEXT,
    ip_address  VARCHAR(64),
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- -------------------------------------------------------------
-- 8. 约束索引
-- -------------------------------------------------------------

CREATE INDEX idx_reviewer_keywords_reviewer ON reviewer_keywords (reviewer_id);

CREATE INDEX idx_papers_submitter ON papers (submitter_id);
CREATE INDEX idx_papers_status ON papers (status);
CREATE INDEX idx_papers_type ON papers (type_code);

CREATE INDEX idx_paper_authors_paper ON paper_authors (paper_id);
CREATE INDEX idx_author_affiliations_author ON author_affiliations (paper_author_id);
CREATE INDEX idx_paper_keywords_paper ON paper_keywords (paper_id);
CREATE INDEX idx_paper_files_paper ON paper_files (paper_id);
CREATE INDEX idx_paper_status_history_paper ON paper_status_history (paper_id, changed_at);

-- 同一篇论文的通讯作者邮箱不能重复
CREATE UNIQUE INDEX uk_paper_authors_corr_email
    ON paper_authors (paper_id, email)
    WHERE is_corresponding = TRUE;

-- 通讯作者次序（一通、二通……）在论文内唯一
CREATE UNIQUE INDEX uk_paper_authors_corr_order
    ON paper_authors (paper_id, corresponding_order)
    WHERE is_corresponding = TRUE;

CREATE INDEX idx_review_rounds_paper ON review_rounds (paper_id);
CREATE INDEX idx_review_assignments_reviewer ON review_assignments (reviewer_id, status);
CREATE INDEX idx_admin_alerts_unread ON admin_alerts (is_read, created_at);
CREATE INDEX idx_mail_outbox_email ON mail_outbox (to_email, created_at);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);

CREATE INDEX idx_review_bids_paper ON review_bids (paper_id);
CREATE INDEX idx_review_bids_reviewer ON review_bids (reviewer_id);
CREATE INDEX idx_review_conflicts_paper ON review_conflicts (paper_id);
CREATE INDEX idx_notifications_user_unread
    ON notifications (user_id, is_read, created_at DESC);

-- -------------------------------------------------------------
-- 9. 视图：管理端列表与统计
-- -------------------------------------------------------------

-- 论文概览：作者列表、关键词数量
CREATE VIEW v_paper_overview AS
SELECT
    p.id,
    p.paper_no,
    p.title_zh,
    p.title_en,
    p.status,
    p.submitted_at,
    p.submitter_id,
    (SELECT string_agg(pa.name, ', ' ORDER BY pa.seq_no)
       FROM paper_authors pa WHERE pa.paper_id = p.id) AS author_names,
    (SELECT COUNT(*) FROM paper_keywords pk WHERE pk.paper_id = p.id) AS keyword_count
FROM papers p;

-- 专家工作量
CREATE VIEW v_reviewer_workload AS
SELECT
    ra.reviewer_id,
    SUM(CASE WHEN ra.status = 'ASSIGNED' THEN 1 ELSE 0 END) AS pending_count,
    SUM(CASE WHEN ra.status = 'SUBMITTED' THEN 1 ELSE 0 END) AS completed_count,
    COUNT(*) AS total_count
FROM review_assignments ra
GROUP BY ra.reviewer_id;

-- 论文评审汇总：录用票与拒稿票
CREATE VIEW v_paper_review_summary AS
SELECT
    p.id AS paper_id,
    p.paper_no,
    COUNT(r.id) AS review_count,
    SUM(CASE WHEN r.recommendation IN ('STRONGLY_ACCEPT', 'ACCEPT', 'WEAKLY_ACCEPT') THEN 1 ELSE 0 END) AS accept_votes,
    SUM(CASE WHEN r.recommendation IN ('STRONGLY_REJECT', 'REJECT', 'WEAKLY_REJECT') THEN 1 ELSE 0 END) AS reject_votes
FROM papers p
LEFT JOIN review_rounds rr ON rr.paper_id = p.id
LEFT JOIN review_assignments ra ON ra.round_id = rr.id
LEFT JOIN reviews r ON r.assignment_id = ra.id
GROUP BY p.id, p.paper_no;

-- 投稿趋势：按月统计
CREATE VIEW v_submission_trend AS
SELECT to_char(submitted_at, 'YYYY-MM') AS month,
       COUNT(*) AS paper_count
FROM papers
WHERE submitted_at IS NOT NULL
GROUP BY to_char(submitted_at, 'YYYY-MM')
ORDER BY month;

-- 录用统计
CREATE VIEW v_decision_stats AS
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
CREATE VIEW v_reviewer_load_rank AS
SELECT reviewer_id,
       pending_count,
       completed_count,
       total_count,
       RANK() OVER (ORDER BY pending_count DESC, reviewer_id) AS load_rank
FROM v_reviewer_workload;

-- 自动分配候选：关键词命中 + 邮箱 COI + 同单位提示 + 竞标 + 声明冲突
CREATE VIEW v_paper_reviewer_candidates AS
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

-- -------------------------------------------------------------
-- 10. 触发器
-- -------------------------------------------------------------
-- openGauss 只有 sysadmin 能在 public schema 中创建函数，
-- 因此触发器定义单独放在 database/triggers.sql，由管理员账号执行。
