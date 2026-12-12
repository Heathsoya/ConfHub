# 演示数据使用说明

> 目标：一条可重复执行的演示数据链路，覆盖会议内容、评审账号、论文、评审意见、决定和统计。
> 所有脚本幂等：重复执行只补齐缺失行，不会重复插入。

## 1. 文件

| 文件 | 内容 |
|---|---|
| `demo_data.sql` | 会议信息/CFP、重要日期、专题、主办协办、内容专家、报告、日程、通知、4 条参会报名 |
| `demo_academic.sql` | 3 个作者、10 个评审、20 篇论文、作者/单位/关键词/文件、15 个评审轮次、30 条分配、24 条评审、决定、状态历史、2 条提醒 |
| `demo_m7.sql` | 15 条竞标、2 条 COI、8 条站内通知（管理员 5 条未读） |
| `demo_m8_states.sql` | 把 D02 置为“待提交修改稿”，补修改通知和 reviewer06 待评审通知 |
| `demo_assets/ConfHub-Demo-Paper.pdf` | 所有演示论文共用的占位正文，用于预览和下载 |

## 2. 前置条件

`schema.sql`、`seed.sql`、`triggers.sql` 和 `V001`–`V009` 已执行。脚本本身不创建函数；`V009` 需 `omm` 执行，其余可用应用账号 `confhub_app`。

## 3. 应用步骤

### 3.1 复制演示 PDF

```bash
mkdir -p backend/uploads/papers/demo
cp database/demo_assets/ConfHub-Demo-Paper.pdf \
   backend/uploads/papers/demo/sample-paper.pdf
```

### 3.2 导入 SQL（Docker 版 openGauss）

```bash
docker cp database/demo_data.sql     opengauss:/tmp/demo_data.sql
docker cp database/demo_academic.sql opengauss:/tmp/demo_academic.sql
docker cp database/demo_m7.sql       opengauss:/tmp/demo_m7.sql
docker cp database/demo_m8_states.sql opengauss:/tmp/demo_m8_states.sql

docker exec opengauss bash -lc '
  export LD_LIBRARY_PATH=/usr/local/opengauss/lib:$LD_LIBRARY_PATH
  /usr/local/opengauss/bin/gsql -U confhub_app -d confhub -p 5432 \
    -W "你的数据库密码" -v ON_ERROR_STOP=1 -f /tmp/demo_data.sql
  /usr/local/opengauss/bin/gsql -U confhub_app -d confhub -p 5432 \
    -W "你的数据库密码" -v ON_ERROR_STOP=1 -f /tmp/demo_academic.sql
  /usr/local/opengauss/bin/gsql -U confhub_app -d confhub -p 5432 \
    -W "你的数据库密码" -v ON_ERROR_STOP=1 -f /tmp/demo_m7.sql
  /usr/local/opengauss/bin/gsql -U confhub_app -d confhub -p 5432 \
    -W "你的数据库密码" -v ON_ERROR_STOP=1 -f /tmp/demo_m8_states.sql
'
```

本机 `gsql`/`psql` 可直接连接 `127.0.0.1:15432`，命令等价。

> 只导入开发库 `confhub`，**不要**导入 `confhub_test`，否则会影响自动化测试。

## 4. 演示账号

密码统一为 `Demo@2026`（BCrypt 哈希写死在脚本中）。

| 角色 | 账号 | 人数 |
|---|---|---|
| 管理员 | `admin@confhub.local`（密码见本地 `application-local.yml`，不提交） | 1 |
| 作者 | `author01@demo.confhub.local` – `author03@demo.confhub.local` | 3 |
| 评审专家 | `reviewer01@demo.confhub.local` – `reviewer10@demo.confhub.local` | 10 |

评审专家的中文姓名：王建国、李明、张华、刘芳、陈晨、杨帆、赵磊、周婷、徐鹏、孙悦，分布在 10 所高校。

## 5. 数据分布

### 5.1 论文状态（20 篇）

| 状态 | 数量 | 说明 |
|---|---|---|
| DRAFT | 2 | 无正文文件，可演示编辑/上传/提交 |
| SUBMITTED | 3 | 待创建评审方案，可演示自动分配 |
| UNDER_REVIEW | 4 | 已发布轮次，部分评审未提交 |
| REVIEW_RETURNED | 4 | 评审意见已全部返回，待决定 |
| ACCEPTED | 3 | 已录用，可演示作者定稿上传 |
| FINAL_SUBMITTED | 1 | 已提交定稿 |
| REJECTED | 3 | 未录用 |

### 5.2 评审与统计

- 15 个评审轮次、30 条分配，10 位评审每人 3 篇，负载均衡。
- 24 条评审意见；6 条分配仍为 `ASSIGNED`，用于演示工作台待办和提醒。
- 录用统计：已决定 7 篇，录用 4 篇，未录用 3 篇，录用率 57.14%。
- 投稿趋势覆盖 2026-06 至 2026-09。
- 2 条管理员提醒（1 条未读）。

## 6. 实现说明（答辩可讲）

1. **先 DRAFT 后 SUBMITTED**：脚本先插入论文和子表，再 `UPDATE status='SUBMITTED'`，真实触发 `validate_paper_submission`，因此演示数据本身验证了标题/摘要、MAIN 文件、3–5 个中英文关键词、作者和通讯作者约束。
2. **幂等**：用户、论文、子表、轮次、分配、评审、提醒都用 `NOT EXISTS` 或状态条件保护；重复执行输出 `INSERT 0 0`。
3. **文件与数据库分离**：数据库只存 `papers/demo/sample-paper.pdf` 相对路径，磁盘文件由复制步骤提供；路径校验仍由 `PaperFileStorage` 负责。
4. **临时表**：`tmp_demo_*` 只存在于当前会话，脚本结束前显式删除，不污染 schema。
