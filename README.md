# ConfHub 学术会议管理系统

ConfHub 是《数据库系统》课程大作业：面向**单个学术会议**的会议官网 + 投稿评审管理系统。系统覆盖会议信息发布、论文投稿、专家评审、录用决定、定稿提交、会议日程、通知和参会报名。

## 功能概览

### 公共前台

- 首页：会议介绍、紧急通知、主办/协办 logo 与链接
- 会议征文：主题、写作要求、重要日期、专题、资料下载、投稿入口
- 专家介绍：主席、委员、主题报告专家、个人主页
- 主题报告：报告名称、报告人、简介、PPT
- 会议日程：地点、住宿、时间安排
- 重要通知：有效通知、紧急置顶、PDF
- 参会报名：姓名/邮箱/单位/类型，邮箱唯一

### 作者投稿

- 邮箱注册，系统生成初始密码并写入模拟收件箱
- 个人资料维护（性别、学历、职称、单位、邮编、电话、简介、照片地址）
- 多篇论文、随机论文编号
- 中英文标题/摘要、3–5 个中英文关键词
- 多作者、多单位、并列一作、多通讯作者及次序
- 作者上移/下移/拖拽、多补充文件
- 草稿保存、正文上传、提交送审、预览/下载/修改/删除
- 录用后提交定稿

### 评审

- 管理员批量导入评审专家/开户并发送初始密码
- 评审工作台、任务详情、结构化评审表（8 项评分 + 录用建议 + 意见/拒稿原因）
- 一轮全部提交后论文进入“评审意见已返回”
- 竞标（EAGER/WILLING/NEUTRAL/RELUCTANT）、研究方向匹配、正式 COI 声明

### 管理端

- 内容管理：会议信息、重要日期、主办/协办、通知、资料、专题、报告、专家、日程
- 论文管理：列表/筛选/分页/详情、预览/下载、录用/未录用决定
- 评审方案：候选评分、自动/手动分配、发布、专家不足提醒
- 多轮评审：要求修改 → 作者替换正文 → 重新提交 → 下一轮
- 定时自动分配：开关/间隔/目标人数/是否自动发布、立即执行
- 统计看板、提醒、报名列表/CSV 导出、站内通知

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3、Element Plus、Pinia、Vue Router、Axios、Vite |
| 后端 | Java 17、Spring Boot 3.3.5、原生 JDBC、HikariCP |
| 数据库 | openGauss 7.x（PostgreSQL 兼容） |
| 测试 | JUnit 5 + Spring Boot Test，真实 `confhub_test` 数据库 |
| 构建 | Maven 3.9、Node.js 20+ |

## 项目结构

```text
ConfHub/
├── backend/              # Spring Boot 后端
│   ├── src/main/java/com/confhub/
│   │   ├── admin/        # 管理端：论文/方案/内容/统计/提醒/报名/自动分配
│   │   ├── auth/         # 注册/登录/退出/me
│   │   ├── common/       # 响应、JDBC、事务、异常、Session/角色
│   │   ├── notification/ # 站内通知
│   │   ├── paper/        # 投稿/文件/定稿/检索
│   │   ├── portal/       # 公共门户
│   │   ├── review/       # 评审
│   │   └── reviewer/     # 评审资料、竞标/COI
│   └── src/test/java/    # 95 个集成测试
├── frontend/             # Vue 3 前端
│   └── src/
│       ├── api/ views/ components/ stores/ utils/ router/
├── database/
│   ├── schema.sql        # 33 表、索引、7 视图
│   ├── seed.sql          # 字典与初始行
│   ├── triggers.sql      # 函数 + 8 触发器（omm）
│   ├── migrations/       # V001–V010
│   ├── demo_*.sql        # 演示数据
│   └── README-demo.md
└── docs/                 # 设计、交接、交付说明书、演示脚本
```

## 快速启动

### 1. 数据库

准备 openGauss（示例为 Docker 容器 `opengauss`，端口 `15432`）。

```bash
# 建表、字典、触发器
gsql -U confhub_app -d confhub -f database/schema.sql
gsql -U confhub_app -d confhub -f database/seed.sql
gsql -U omm       -d confhub -f database/triggers.sql

# 迁移（V009 需 omm，其余可用 confhub_app）
gsql -U confhub_app -d confhub -f database/migrations/V001__paper_fts.sql
# ... V002–V010
```

### 2. 演示数据（可选，推荐）

```bash
mkdir -p backend/uploads/papers/demo
cp database/demo_assets/ConfHub-Demo-Paper.pdf \
   backend/uploads/papers/demo/sample-paper.pdf

# 按顺序执行：
# demo_data.sql → demo_academic.sql → demo_m7.sql → demo_m8_states.sql
```

详细命令见 [database/README-demo.md](database/README-demo.md)。

### 3. 配置

```bash
cp backend/src/main/resources/application-local.yml.example \
   backend/src/main/resources/application-local.yml
```

填写本地数据库密码和管理员初始密码。`application-local.yml` 已被 `.gitignore` 忽略，不会提交。

### 4. 启动

```bash
# 后端（默认 8081；本机端口被保留时用 18081）
cd backend
mvn spring-boot:run
# 或 mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=18081

# 前端
cd frontend
npm install
npm run dev
# 后端用 18081 时：
# VITE_API_TARGET=http://localhost:18081 npm run dev
```

- 前端：`http://localhost:5173`
- 后端健康检查：`http://127.0.0.1:8081/api/health`
- 数据库：`127.0.0.1:15432/confhub`

## 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | `admin@confhub.local` | 本地 `application-local.yml` |
| 作者 | `author01–03@demo.confhub.local` | `Demo@2026` |
| 评审 | `reviewer01–10@demo.confhub.local` | `Demo@2026` |

完整按功能演示步骤见 [docs/15-完整功能演示脚本.md](docs/15-完整功能演示脚本.md)。

## 测试与构建

```bash
# 后端：需要 confhub_test，已应用 V001–V010
cd backend
mvn test

# 前端
cd frontend
npm run build
```

当前：**95 个 JUnit 集成测试通过**，前端构建通过。

## 文档

| 文档 | 内容 |
|---|---|
| [docs/01-项目结构与代码解析.md](docs/01-项目结构与代码解析.md) | 文件架构、阅读顺序 |
| [docs/08-项目亮点与扩展设计.md](docs/08-项目亮点与扩展设计.md) | 分配算法、多轮评审、自动分配设计 |
| [docs/10-新手代码导读.md](docs/10-新手代码导读.md) | Java/Spring/JDBC/Vue 基础与阅读路线 |
| [docs/11-开发问题与决策记录.md](docs/11-开发问题与决策记录.md) | 设计取舍、踩坑、答辩素材 |
| [docs/13-扩展点与答辩指南.md](docs/13-扩展点与答辩指南.md) | 老师可能提问的扩展方向与改动位置 |
| [docs/14-课程需求对照表.md](docs/14-课程需求对照表.md) | 每条课程要求 → 实现位置 |
| [docs/15-完整功能演示脚本.md](docs/15-完整功能演示脚本.md) | 按账号逐步演示 |
| [docs/交付文档/](docs/交付文档/) | 需求/系统/数据库/测试四份说明书 |

## 已知限制

- 单会议模型（`conference_info` 单行），不支持多会议租户。
- 邮件为模拟收件箱，未接入真实 SMTP。
- Word 不内嵌预览，仅下载；PDF/图片可内嵌。
- 评审专家导入/开户照片使用地址字段；内容管理中的专家照片支持文件上传。
- 修改密码/找回密码、全局最优分配、论文相似度、审计触发器为扩展项，见 `docs/13`。

## 说明

本项目为课程作业，未接入第三方业务代码；所有 SQL、业务代码和前端页面均按课程要求自行实现。
