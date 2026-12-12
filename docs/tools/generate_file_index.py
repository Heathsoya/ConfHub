"""扫描实际代码文件，重建 docs/01-项目结构与代码解析.md 的 §0.5 完整文件索引。

用法：在项目根目录执行
    python docs/tools/generate_file_index.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

BACKEND_CURATED = {
    "ConfHubApplication": "启动类；开启 @EnableScheduling",
    "AdminInitializer": "启动时创建管理员账号",
    "AdminAlertController": "提醒列表/标记已读",
    "AdminAssignmentPolicyController": "自动分配策略读取/保存/立即执行",
    "AdminContentController": "会议信息/日期/专题/日程 CRUD",
    "AdminContentFileController": "单位/通知/资料/报告/专家 CRUD + 文件",
    "AdminExpertController": "报告专家开户/列表",
    "AdminReviewerController": "评审专家批量导入",
    "AdminPaperController": "管理员论文列表/详情/决定/要求修改",
    "AdminPaperFileController": "管理员下载论文文件",
    "AdminPaperFinalFileController": "管理员下载定稿",
    "AdminReviewPlanController": "评审方案/候选/分配/发布",
    "AdminRegistrationController": "报名列表/CSV 导出",
    "AdminStatsController": "统计看板接口",
    "AuthController": "注册/登录/退出/当前用户",
    "HealthController": "健康检查 /api/health",
    "MailInboxController": "公开模拟收件箱/我的邮件",
    "MailOutboxController": "管理员模拟发件箱",
    "NotificationController": "本人通知分页/未读数/已读",
    "PaperController": "论文类型/列表/详情/CRUD/提交/检索",
    "PaperFileController": "论文正文与补充文件上传/下载/删除",
    "PaperFinalFileController": "作者定稿上传/下载",
    "PublicContentController": "公共首页/征文/专家/报告/日程/通知/资料/报名/文件",
    "ReviewController": "评审工作台/任务详情/提交评审",
    "ReviewerController": "评审申请/评审资料",
    "ReviewerBiddingController": "竞标/撤回竞标/声明/撤回 COI",
    "ProfileController": "个人资料查看/修改",
    "AdminAccountService": "评审导入、报告专家开户（账号/角色/专家/邮件）",
    "AdminAlertService": "提醒查询与已读",
    "AutoAssignmentService": "定时扫描/间隔判断/立即执行自动分配",
    "AdminContentService": "会议信息/日期/专题/日程业务",
    "AdminContentFileService": "单位/通知/资料/报告/专家与内容文件业务",
    "AdminPaperService": "管理员论文详情/决定/要求修改",
    "AdminReviewPlanService": "轮次创建/候选评分/自动与手动分配/发布",
    "AdminRegistrationService": "报名筛选/分页/CSV",
    "AdminStatsService": "趋势/录用/负载统计",
    "AuthService": "注册事务、登录校验、当前用户",
    "MailService": "写入模拟邮件、分页与收件箱",
    "NotificationService": "通知写入、管理员广播、列表与已读",
    "PaperService": "草稿/更新/提交/检索/多轮提交",
    "PaperFileService": "正文与补充文件存储、替换、删除、权限",
    "PaperFinalFileService": "定稿上传/下载",
    "PublicContentService": "公共内容聚合与报名",
    "ReviewService": "工作台/任务详情/评审提交/轮次状态流转",
    "ReviewerService": "申请评审/评审资料维护",
    "ProfileService": "个人资料修改，报告专家同步 experts",
    "JdbcHelper": "连接获取、事务提交/回滚、异常包装",
    "SqlErrors": "SQLState/唯一冲突识别",
    "ApiResponse": "统一响应 {code,message,data}",
    "PageResponse": "分页响应 {items,total,page,size}",
    "BusinessException": "业务异常与 HTTP 状态码",
    "DataAccessException": "数据库访问异常包装",
    "GlobalExceptionHandler": "Controller 全局异常映射",
    "PasswordService": "随机密码生成与 BCrypt 哈希/校验",
    "AuthContext": "从请求属性取 userId/roles",
    "AuthInterceptor": "Session 登录态与 @RequireRole 检查",
    "RequireRole": "角色权限注解",
    "SessionKeys": "Session 属性名常量",
    "WebConfig": "注册拦截器并放行公开路径",
    "ExpertDao": "专家查询/开户写入/资料同步",
    "PaperDao": "论文主表 SQL/投影/状态更新/检索",
    "PaperFileDao": "论文文件 SQL",
    "PaperFileStorage": "论文文件磁盘存储/路径校验",
    "ContentFileStorage": "会议内容文件分类存储",
    "ReviewRoundDao": "轮次锁/创建/发布/完成",
    "ReviewAssignmentDao": "工作台/分配/状态/权限查询",
    "ReviewDao": "评审表 SQL",
    "ReviewBiddingDao": "竞标/COI SQL",
    "NotificationDao": "通知 SQL",
    "AutoAssignmentPolicyDao": "自动分配策略 SQL",
}

BACKEND_TYPES = [
    ("Controller", "HTTP 接口"),
    ("Dao", "SQL/映射"),
    ("Service", "业务/事务"),
    ("Storage", "文件存储"),
    ("Dto", "请求/响应结构"),
    ("Model", "数据库行模型"),
    ("Config", "Spring 配置"),
    ("Initializer", "启动初始化"),
    ("Exception", "异常"),
]


def backend_type(name: str, rel: Path) -> str:
    if "dto" in rel.parts:
        return "请求/响应结构"
    if "model" in rel.parts:
        return "数据库行模型"
    for suffix, label in BACKEND_TYPES:
        if name.endswith(suffix):
            return label
    if name in {"JdbcHelper", "SqlErrors"}:
        return "JDBC/事务基础"
    if name in {"PasswordService", "AuthContext", "AuthInterceptor", "RequireRole", "SessionKeys"}:
        return "认证/授权"
    if name in {"ApiResponse", "PageResponse"}:
        return "统一响应"
    return "Java 类"


FRONTEND_CURATED = {
    "main.js": "应用入口：Pinia/Router/Element Plus",
    "App.vue": "顶部导航（公共/个人/评审/管理）+ router-view",
    "router/index.js": "路由表、登录/角色守卫",
    "assets/main.css": "全局样式",
    "HomeView": "公共会议首页",
    "CfpView": "会议征文",
    "ExpertsView": "专家介绍",
    "ReportsView": "主题报告",
    "ScheduleView": "会议日程",
    "NoticesView": "重要通知",
    "AttendeeRegisterView": "参会报名",
    "LoginView": "登录",
    "RegisterView": "邮箱注册",
    "ProfileView": "个人资料/申请评审",
    "PublicMailboxView": "公开模拟收件箱",
    "MyMailView": "我的邮件",
    "ReviewerProfileView": "评审资料",
    "PapersListView": "我的论文列表",
    "PaperEditView": "论文新建/编辑",
    "PaperDetailView": "论文详情/预览/修改稿",
    "ReviewerWorkbenchView": "评审工作台",
    "ReviewAssignmentView": "评审表",
    "ReviewerBiddingView": "论文竞标/COI",
    "NotificationsView": "站内通知中心",
    "AdminPapersView": "管理员论文列表",
    "AdminPaperDetailView": "管理员论文详情/决定/要求修改",
    "AdminReviewPlanView": "评审方案/候选/分配/发布",
    "AdminAssignmentPolicyView": "定时自动分配设置",
    "AdminStatsView": "统计看板",
    "AdminAlertsView": "管理员提醒",
    "AdminMailboxView": "管理员模拟邮箱",
    "AdminReviewerImportView": "评审专家批量导入",
    "AdminExpertView": "报告专家开户",
    "AdminContentView": "会议内容管理 9 面板",
    "AdminRegistrationsView": "报名管理/CSV",
    "AuthorEditor": "多作者编辑/排序/通讯作者",
    "AffiliationEditor": "作者多单位编辑",
    "KeywordEditor": "中英文关键词编辑",
    "PaperFileUploader": "论文文件上传/替换/删除",
    "MailTable": "模拟邮件表格",
    "ContentFileField": "管理端文件选择",
    "ContentFileField.vue": "管理端文件选择",
    "auth.js": "Pinia 登录用户/角色",
    "notifications.js": "Pinia 未读通知数",
    "format.js": "时间/文件大小格式化",
    "publicLabels.js": "公共枚举中文标签",
    "reviewOptions.js": "评审表选项与标签",
}


def frontend_role(path: Path) -> tuple[str, str]:
    name = path.stem
    if path.parent.name == "api":
        return "API 封装", f"接口封装：{name}"
    if path.parent.name == "stores":
        labels = {
            "auth": "登录用户/角色",
            "notifications": "未读通知数",
        }
        return "Pinia store", labels.get(name, f"共享状态：{name}")
    if name in FRONTEND_CURATED:
        return "前端文件", FRONTEND_CURATED[name]
    if path.name in FRONTEND_CURATED:
        return "前端文件", FRONTEND_CURATED[path.name]
    if path.parent.name == "views":
        return "页面", f"页面：{name}"
    if path.parent.name == "components" or path.parent.name == "adminContent":
        return "组件", f"组件：{name}"
    if path.parent.name == "utils":
        return "工具", f"工具：{name}"
    return "前端文件", path.name


TEST_CURATED = {
    "AuthServiceIntegrationTest": "注册事务/重复邮箱/密码错误",
    "DatabaseConstraintIntegrationTest": "唯一/外键/CHECK/触发器/事务/防注入",
    "PaperServiceIntegrationTest": "草稿/全量替换/提交/触发器/检索/作者约束",
    "PaperFileServiceIntegrationTest": "文件上传/替换/删除/越权/状态只读",
    "PaperFinalFileServiceIntegrationTest": "定稿上传/权限/防重复",
    "ReviewServiceIntegrationTest": "工作台/403/评审提交/状态流转",
    "MultiRoundReviewIntegrationTest": "修改稿/第二轮/决定",
    "ReviewBiddingServiceIntegrationTest": "竞标/COI/评分/自动分配偏好",
    "NotificationServiceIntegrationTest": "通知分页/已读/事件/事务",
    "PublicContentServiceIntegrationTest": "公共首页/CFP/通知有效期/报名",
    "AdminAlertServiceIntegrationTest": "提醒列表/已读/404",
    "AutoAssignmentServiceIntegrationTest": "立即执行/幂等/自动发布/定时",
    "AdminContentServiceIntegrationTest": "会议/日期/专题/日程 CRUD",
    "AdminContentFileServiceIntegrationTest": "内容文件生命周期/引用保护",
    "AdminPaperServiceIntegrationTest": "管理员列表/详情/决定",
    "AdminReviewPlanServiceIntegrationTest": "候选/分配/发布/专家不足",
    "AdminRegistrationServiceIntegrationTest": "报名筛选/CSV BOM",
    "AdminStatsServiceIntegrationTest": "趋势/录用/负载",
}

DATABASE_CURATED = {
    "schema.sql": "33 表、22 索引、7 视图",
    "seed.sql": "字典、会议初始行、自动分配策略",
    "triggers.sql": "2 函数 + 8 触发器（omm）",
    "demo_data.sql": "会议内容/专家/报告/日程/通知/报名演示数据",
    "demo_academic.sql": "账号/20 论文/轮次/分配/评审/决定演示数据",
    "demo_m7.sql": "竞标/COI/通知演示数据",
    "demo_m8_states.sql": "修改稿/待评审状态补充",
    "README-demo.md": "演示数据使用说明",
}
for i, name in enumerate([
    "V001__paper_fts.sql", "V002__paper_main_file_unique.sql",
    "V003__paper_draft_nullable_and_submit_check.sql",
    "V004__review_assignment_and_stats.sql", "V005__conference_cfp_text.sql",
    "V006__notifications.sql", "V007__review_bidding_and_conflicts.sql",
    "V008__revision_requested_status.sql", "V009__candidate_view_bids.sql",
    "V010__auto_assignment_policy.sql",
], start=1):
    DATABASE_CURATED[name] = "迁移 V%03d" % i


def table(headers, rows):
    out = ["| " + " | ".join(headers) + " |",
           "|" + "|".join(["---"] * len(headers)) + "|"]
    out += ["| " + " | ".join(str(c) for c in row) + " |" for row in rows]
    return "\n".join(out)


def build():
    backend_files = sorted(
        (p for p in (ROOT / "backend/src/main/java/com/confhub").rglob("*.java")),
        key=lambda p: p.relative_to(ROOT / "backend/src/main/java/com/confhub").as_posix(),
    )
    backend_rows = []
    for p in backend_files:
        rel = p.relative_to(ROOT / "backend/src/main/java/com/confhub")
        kind = backend_type(p.stem, rel)
        role = BACKEND_CURATED.get(p.stem, f"{kind}：{p.stem}")
        backend_rows.append((rel.parent.as_posix() or "root", p.name, kind, role))

    test_files = sorted(
        (p for p in (ROOT / "backend/src/test/java/com/confhub").rglob("*.java")),
        key=lambda p: p.relative_to(ROOT / "backend/src/test/java/com/confhub").as_posix(),
    )
    test_rows = []
    for p in test_files:
        rel = p.relative_to(ROOT / "backend/src/test/java/com/confhub")
        test_rows.append((rel.as_posix(), TEST_CURATED.get(p.stem, "集成测试")))

    frontend_files = sorted(
        (p for p in (ROOT / "frontend/src").rglob("*") if p.is_file()),
        key=lambda p: p.relative_to(ROOT / "frontend/src").as_posix(),
    )
    frontend_rows = []
    for p in frontend_files:
        rel = p.relative_to(ROOT / "frontend/src")
        kind, role = frontend_role(p)
        frontend_rows.append((rel.as_posix(), kind, role))

    db_files = sorted(
        (p for p in (ROOT / "database").rglob("*") if p.is_file()),
        key=lambda p: p.relative_to(ROOT / "database").as_posix(),
    )
    db_rows = []
    for p in db_files:
        rel = p.relative_to(ROOT / "database")
        role = DATABASE_CURATED.get(p.name)
        if not role:
            role = "演示 PDF" if p.suffix == ".pdf" else "数据库文件"
        db_rows.append((rel.as_posix(), role))

    parts = []
    parts.append("### 0.5 完整文件索引（自动生成）\n")
    parts.append("> §0.3 是文件架构概览；本索引扫描实际文件生成，用来确认“没有漏文件”。")
    parts.append("> DTO/Model 只列职责；逐行讲解按模块看 `docs/10`、`docs/modules/*`。")
    parts.append("> 重新生成：`python docs/tools/generate_file_index.py`。\n")
    parts.append(f"#### 后端主代码（{len(backend_rows)} 个 Java 文件）\n")
    parts.append(table(["包", "文件", "类型", "职责"], backend_rows))
    parts.append(f"\n#### 后端测试（{len(test_rows)} 个测试类）\n")
    parts.append(table(["文件", "覆盖重点"], test_rows))
    parts.append(f"\n#### 前端（{len(frontend_rows)} 个文件）\n")
    parts.append(table(["文件", "类型", "职责"], frontend_rows))
    parts.append(f"\n#### 数据库脚本（{len(db_rows)} 个文件）\n")
    parts.append(table(["文件", "职责"], db_rows))
    parts.append("\n")
    return "\n".join(parts)


def update_doc(section: str):
    doc = ROOT / "docs/01-项目结构与代码解析.md"
    text = doc.read_text(encoding="utf-8")
    start_marker = "### 0.5 完整文件索引"
    end_marker = "## 1. 为什么要这样架构"
    start = text.find(start_marker)
    end = text.find(end_marker)
    if end == -1:
        raise SystemExit("未找到 §1 标记，无法插入")
    if start == -1:
        # 首次生成：直接插到 §1 前
        doc.write_text(text[:end] + section + "\n" + text[end:], encoding="utf-8")
    else:
        doc.write_text(text[:start] + section + "\n" + text[end:], encoding="utf-8")
    print("updated", doc)


if __name__ == "__main__":
    update_doc(build())
