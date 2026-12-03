# 高校科研项目管理信息系统（URPMS）

计算机系统综合设计 · 管理信息系统方向 · 单人项目

面向高校科研项目全生命周期的管理系统，覆盖**申报 → 审批 → 执行 → 结题**的完整业务闭环，
包含三角色权限、数据权限隔离、经费额度控制与统计报表。

---

## 一、快速启动

环境要求：**JDK 17**、Maven 3.8+、**MySQL 8.0+（已启动）**。首次运行需联网下载依赖。

**第 1 步：初始化数据库**（只需执行一次；脚本含 `DROP TABLE`，属破坏性重建）

```bash
mysql -uroot -p --default-character-set=utf8mb4 < src/main/resources/db/mysql/schema.sql
mysql -uroot -p --default-character-set=utf8mb4 < src/main/resources/db/mysql/data.sql
```

- `schema.sql` 自带 `CREATE DATABASE IF NOT EXISTS urpms` 与 `USE urpms`，无需手工建库；
- 应用侧 `spring.sql.init.mode=never`，**不会自动建表**，务必先执行上面两条。

**第 2 步：构建并启动**

```bash
cd urpms
mvn -DskipTests package
java -jar target/urpms.jar --server.port=8080
```

浏览器打开 <http://localhost:8080>

- 数据源固定为 MySQL；连接参数可用环境变量覆盖：`DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USER` / `DB_PASSWORD`，
  默认 `127.0.0.1:3306/urpms`、`root/123456`。
- Windows 下可直接双击 `start.bat`（自动优先使用 `JDK17`）。

### 日常启动（关机后重新开机）

MySQL 服务 `MySQL80` 已设为**自动启动**，开机后无需手动操作。只需启动应用本身：

**方式一（推荐）**：双击项目根目录的 `启动.bat`。它会依次检查 MySQL 服务、jar 包、8080 端口，然后启动并打开浏览器。

**方式二**：在项目根目录的终端中执行

```bash
java -jar target/urpms.jar --server.port=8080
```

- **不需要重新打包**，`target/urpms.jar` 已存在，除非改过代码。
- 若本机默认 `java` 不是 17，请用 `JAVA_HOME` 或绝对路径指定 JDK 17。
- **停止**：在运行窗口按 `Ctrl+C`。
- 若提示端口 8080 被占用，说明已有一个实例在跑，直接访问 <http://localhost:8080> 即可。
- 若 MySQL 未启动：以管理员身份打开终端，执行 `net start MySQL80`。

### 演示账号（密码均为 `123456`）

| 角色 | 账号 | 姓名 | 说明 |
|---|---|---|---|
| 科研处管理员 | `admin` | 系统管理员 | 终审、结题确认、用户与通知管理 |
| 教师 | `t001` | 张伟 | 指导并审核学生申报 |
| 教师 | `t002` | 李娜 | 另一位指导教师 |
| 学生 | `s001` | 王强 | 主持 2 个项目 |
| 学生 | `s002` | 刘洋 | 主持 1 个项目 |
| 学生 | `s003` | 陈静 | 材料学院，用于验证跨学院数据隔离 |

> **JDK 必须用 17**。若本机默认 `java` 是更高版本（如 25），Spring Boot 3.3.5 与 Lombok 1.18.36
> 可能无法启动，请显式指定 `JDK17\bin\java.exe`；构建时同样需将 `JAVA_HOME` 指向 JDK 17。

---

## 二、技术栈

| 层次 | 技术选型 |
|---|---|
| 后端 | Spring Boot 3.3.5、Spring MVC、MyBatis-Plus 3.5.9、Bean Validation |
| 数据库 | MySQL 8.0（唯一数据源），MyBatis-Plus 分页方言 `DbType.MYSQL` |
| 前端 | Vue 3（组合式 API）、Vue Router 4、Element Plus 2.8、ECharts 5 |
| 构建 | Maven、Spring Boot 可执行 Jar |
| 会话 | HttpSession + 拦截器（单机部署，无 JWT 依赖） |

> 前端采用 Vue 3 全局构建 + 本地静态资源（`static/vendor/`），**不需要 Node 环境和打包步骤**，
> 一个 jar 同时提供页面与接口，避免演示时因前端构建失败导致无法启动。
>
> 界面为浅色体系（暖灰画布 + 纸白侧栏 + 墨绿强调），左侧导航支持收起 / 展开，状态记在浏览器本地；
> 窗口宽度小于 1180px 时自动收成图标栏。

---

## 三、功能模块

| 模块 | 功能点 |
|---|---|
| 认证与权限 | 登录/登出、三角色（学生/教师/管理员）、接口级鉴权、行级数据权限、会话实时回查 |
| 项目申报 | 草稿保存（最小字段即可保存）、材料编辑、成员选择、预算编制、提交申报 |
| 审批流程 | 指导教师审核 → 科研处终审、驳回与意见留痕、审批时间线 |
| 进度跟踪 | 里程碑节点增删改、计划/实际完成日期、进度百分比、整体进度、结题前置校验 |
| 经费管理 | 分科目预算（同一科目唯一）、支出登记（待审批）、**教师/科研处审批**、**科目额度超支拦截**、执行率与可用余额 |
| 成果归档 | 论文/专利/软著/获奖登记、项目关联、新增与编辑查重、检索 |
| 统计报表 | 项目类型/级别/状态分布、学院分布、经费科目结构、近 12 月支出趋势、经费执行明细 |
| 个人中心 | 查看本人资料与项目/成果统计、维护职称与联系方式、自助修改口令 |
| 系统管理 | 用户增改、启用/停用、密码重置、学院维护、通知公告、操作日志 |

### 核心业务规则（代码中的真实约束）

1. **状态机**：8 个状态，仅允许合法迁移。草稿/已驳回可编辑，其余状态一律拒绝修改申报材料。所有迁移使用条件更新（`WHERE status = 原状态`），重复点击或并发请求只有一次生效，不会产生重复审批记录。
2. **进度约束**：只有草稿与执行中的项目可以维护节点；已完成/已终止/审批中的项目只读。节点完成与 100% 进度互相自动补齐，并自动填写实际完成日期。
3. **审批约束**：教师只能审核自己指导的项目，且不能审核本人主持的项目；驳回必须填写意见；审批结果只接受 `PASS`/`REJECT`。
4. **经费约束**：支出登记后为「待审批」，须由该项目的指导教师或科研处审批通过后才计入已支出；额度占用 = 已通过 + 待审批，避免多笔待审叠加突破预算；支出科目必须已列入预算；同一科目在预算中只能出现一次；非执行中项目不可登记支出；支出日期不得晚于今天或早于项目开始日期；金额使用 `DECIMAL` 与 `BigDecimal`，禁止浮点。已通过的支出只有科研处可以冲正删除。
5. **结题前置**：项目至少要有 1 个里程碑节点，且全部完成后才能申请结题；待结题期间节点冻结，管理员确认结题时会再次复核。
6. **数据权限**：学生仅见本人主持与参与的项目；教师额外可见本人指导的项目；管理员可见全部。用户列表、操作日志仅管理员可读；成员、节点、预算、支出、审批记录复用项目可见性校验。
7. **编号生成**：立项通过时按「URP + 年度 + 学院代码 + 4 位流水」生成正式编号，取同前缀最大流水 +1，并有唯一索引兜底。
8. **会话一致性**：拦截器每次请求按用户 id 回查数据库，停用账号或调整角色后立即生效。

---

## 四、目录结构

```
urpms/
├── pom.xml
└── src/main/
    ├── java/com/urpms/
    │   ├── UrpmsApplication.java
    │   ├── auth/                          # 会话用户、上下文、登录拦截器
    │   ├── common/                        # 统一响应、异常处理、口令摘要
    │   ├── config/                        # Web 配置、MyBatis-Plus 分页
    │   ├── controller/                    # 6 个 REST 控制器
    │   ├── dto/                           # 请求表单对象
    │   ├── entity/                        # 11 个实体
    │   ├── enums/ProjectStatus.java       # 状态机定义
    │   ├── mapper/                        # 11 个 Mapper
    │   └── service/                       # 项目/经费/成果/报表/系统 业务层
    └── resources/
        ├── application.yml                # 数据源、MyBatis-Plus 与日志配置
        ├── db/mysql/{schema,data}.sql     # MySQL 版脚本
        └── static/                        # 前端（index.html + js/ + vendor/）
```

---

## 五、接口一览（前缀 `/api`）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/auth/login` | 登录，返回当前用户 |
| POST | `/auth/logout` | 退出登录 |
| GET | `/auth/me` | 获取登录态（按数据库实时刷新角色） |
| GET/PUT | `/profile` | 个人资料与统计、维护职称/邮箱/电话 |
| POST | `/profile/password` | 自助修改口令（校验原密码） |
| GET | `/projects` | 项目分页查询（keyword/status/type/deptId/scope） |
| POST/PUT | `/projects` `/projects/{id}` | 新建/修改申报材料 |
| POST | `/projects/{id}/submit` | 提交申报 |
| POST | `/projects/{id}/approve` | 审核（PASS/REJECT + opinion） |
| POST | `/projects/{id}/finish-apply` | 申请结题 |
| POST | `/projects/{id}/finish-cancel` | 撤销结题申请（负责人） |
| POST | `/projects/{id}/terminate` | 终止项目 |
| DELETE | `/projects/{id}` | 删除草稿/已驳回项目（级联清理子表） |
| GET | `/projects/{id}/members` | 项目成员（复用项目可见性） |
| GET/POST | `/projects/{id}/nodes` | 进度节点查询/新增修改 |
| DELETE | `/projects/{id}/nodes/{nodeId}` | 删除进度节点 |
| GET/PUT | `/projects/{id}/budgets` | 预算查询与保存 |
| GET/POST | `/projects/{id}/expenses` | 支出查询与登记 |
| POST | `/projects/{id}/expenses/{expenseId}/audit` | 支出审批（指导教师 / 管理员） |
| DELETE | `/projects/{id}/expenses/{expenseId}` | 删除支出（待审或已驳回） |
| GET | `/expenses/pending` | 待我审批的支出 |
| GET | `/projects/{id}/fund-summary` | 经费概览与执行率 |
| GET | `/reports/overview` `/reports/charts` | 指标卡与图表数据 |
| GET/POST/PUT/DELETE | `/achievements` | 成果分页查询（可按 projectId 过滤）与增删改 |
| GET | `/system/options` | 学院、正常状态教师/学生下拉 |
| GET/POST | `/system/users` | 用户列表/新增/修改（含启停） |
| POST | `/system/users/{id}/reset-password` | 重置口令 |
| GET/POST | `/system/depts` | 学院列表/新增修改 |
| DELETE | `/system/depts/{id}` | 删除学院（有引用时拒绝） |
| GET/POST/DELETE | `/system/notices` | 通知公告 |
| GET | `/system/logs` | 操作日志（仅管理员） |

统一响应体：`{ "code": 0, "msg": "success", "data": ... }`；`code` 非 0 即业务失败，
`401` 表示未登录，`403` 表示越权。

---

## 六、已知边界（有意不做的部分）

- 未接入文件上传与附件存储，成果与申报书暂以文本描述代替。
- 未接入工作流引擎，审批链固定为「指导教师 → 科研处」两级；可扩展为可配置节点。
- 未接入统一身份认证，使用本地账号体系；未做登录失败次数限制与验证码。
- 未做报表导出、项目变更流程（延期/成员调整/预算调整）与 AI 辅助功能，属后续增强项。
- 报表在服务端内存中聚合，演示与学院级规模足够；单表到十万级时应改为 SQL 聚合或缓存。
- `schema.sql` / `data.sql` 中的库名固定为 `urpms`；如果通过 `DB_NAME` 使用其他库名，需要同步替换脚本中的 `USE urpms`。
- 会话保存在单机内存中，多实例部署需要改为集中式会话或令牌机制；当前拦截器已做到每次请求回查用户状态与角色。

---

## 七、验收

修复后的逐项验收步骤、预期结果与本轮回归记录见
[`docs/URPMS-修复验收清单.md`](../docs/URPMS-修复验收清单.md)。
