-- ============================================================
-- 高校科研项目管理信息系统 · MySQL 建库建表脚本
-- 使用方式：
--   1) mysql -uroot -p < db/mysql/schema.sql
--   2) mysql -uroot -p urpms < db/mysql/data.sql
--   3) java -jar urpms.jar
-- ============================================================

CREATE DATABASE IF NOT EXISTS urpms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE urpms;

DROP TABLE IF EXISTS sys_dept;
CREATE TABLE sys_dept (
    id   INT AUTO_INCREMENT PRIMARY KEY COMMENT '学院ID',
    name VARCHAR(64) NOT NULL COMMENT '学院名称',
    code VARCHAR(16) NOT NULL COMMENT '学院代码',
    UNIQUE KEY uk_dept_name (name),
    UNIQUE KEY uk_dept_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院（组织）';

DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id          INT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录账号',
    password    VARCHAR(128) NOT NULL COMMENT '口令摘要 SHA-256(密码+账号)',
    real_name   VARCHAR(50)  NOT NULL COMMENT '姓名',
    role        VARCHAR(20)  NOT NULL COMMENT '角色 STUDENT/TEACHER/ADMIN',
    dept_id     INT COMMENT '所属学院',
    title       VARCHAR(50) COMMENT '职称或身份',
    email       VARCHAR(100) COMMENT '联系邮箱，本人可在个人中心维护',
    phone       VARCHAR(30) COMMENT '联系电话，本人可在个人中心维护',
    status      INT DEFAULT 1 COMMENT '1 正常 0 停用',
    create_time DATETIME,
    KEY idx_user_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

DROP TABLE IF EXISTS project;
CREATE TABLE project (
    id            INT AUTO_INCREMENT PRIMARY KEY COMMENT '项目ID',
    code          VARCHAR(40) COMMENT '正式项目编号，立项时生成',
    name          VARCHAR(120) NOT NULL COMMENT '项目名称',
    type          VARCHAR(30)  NOT NULL COMMENT '项目类型',
    level         VARCHAR(30) COMMENT '项目级别',
    leader_id     INT NOT NULL COMMENT '负责人（学生）',
    teacher_id    INT COMMENT '指导教师',
    dept_id       INT COMMENT '所属学院',
    start_date    DATE,
    end_date      DATE,
    budget_total  DECIMAL(12,2) DEFAULT 0 COMMENT '预算总额，由预算明细汇总',
    status        VARCHAR(30) NOT NULL COMMENT '状态机取值见 ProjectStatus',
    summary       VARCHAR(2000) COMMENT '研究内容',
    expected      VARCHAR(1000) COMMENT '预期成果',
    apply_time    DATETIME COMMENT '提交时间',
    approve_time  DATETIME COMMENT '立项时间',
    finish_time   DATETIME COMMENT '结题时间',
    create_time   DATETIME,
    update_time   DATETIME,
    deleted       TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 1 已删除，保留审批轨迹',
    KEY idx_project_leader (leader_id),
    KEY idx_project_teacher (teacher_id),
    KEY idx_project_status (status),
    KEY idx_project_deleted (deleted),
    UNIQUE KEY uk_project_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目';

DROP TABLE IF EXISTS project_member;
CREATE TABLE project_member (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    project_id  INT NOT NULL,
    user_id     INT NOT NULL,
    member_role VARCHAR(30) COMMENT '角色说明',
    KEY idx_member_project (project_id),
    KEY idx_member_user (user_id),
    UNIQUE KEY uk_member_project_user (project_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目成员';

DROP TABLE IF EXISTS project_node;
CREATE TABLE project_node (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    project_id  INT NOT NULL,
    name        VARCHAR(80) NOT NULL COMMENT '节点名称',
    plan_date   DATE COMMENT '计划完成日期',
    actual_date DATE COMMENT '实际完成日期',
    progress    INT DEFAULT 0 COMMENT '进度百分比',
    done        INT DEFAULT 0 COMMENT '1 已完成',
    remark      VARCHAR(500),
    KEY idx_node_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='里程碑节点';

DROP TABLE IF EXISTS approval_record;
CREATE TABLE approval_record (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    project_id    INT NOT NULL,
    node          VARCHAR(40) NOT NULL COMMENT '环节名称',
    approver_id   INT,
    approver_name VARCHAR(50),
    result        VARCHAR(20) NOT NULL COMMENT 'PASS/REJECT/SUBMIT/TERMINATE',
    opinion       VARCHAR(500) COMMENT '审批意见，驳回必填',
    create_time   DATETIME,
    KEY idx_approval_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批记录';

DROP TABLE IF EXISTS fund_budget;
CREATE TABLE fund_budget (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    project_id INT NOT NULL,
    subject    VARCHAR(30) NOT NULL COMMENT '预算科目',
    amount     DECIMAL(12,2) NOT NULL COMMENT '科目预算金额',
    KEY idx_budget_project (project_id),
    UNIQUE KEY uk_budget_project_subject (project_id, subject)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='经费预算';

DROP TABLE IF EXISTS fund_expense;
CREATE TABLE fund_expense (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    project_id    INT NOT NULL,
    subject       VARCHAR(30) NOT NULL COMMENT '支出科目',
    amount        DECIMAL(12,2) NOT NULL COMMENT '支出金额',
    expense_date  DATE,
    reason        VARCHAR(255) COMMENT '事由',
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待审批 / APPROVED 已通过 / REJECTED 已驳回',
    auditor_id    INT COMMENT '审批人',
    auditor_name  VARCHAR(50) COMMENT '审批人姓名',
    audit_time    DATETIME COMMENT '审批时间',
    audit_opinion VARCHAR(500) COMMENT '审批意见',
    operator_id   INT,
    create_time   DATETIME,
    KEY idx_expense_project (project_id),
    KEY idx_expense_subject (project_id, subject),
    KEY idx_expense_status (project_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='经费支出';

DROP TABLE IF EXISTS achievement;
CREATE TABLE achievement (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(200) NOT NULL COMMENT '成果名称',
    type         VARCHAR(30)  NOT NULL COMMENT '成果类型',
    level        VARCHAR(30) COMMENT '级别',
    project_id   INT COMMENT '关联项目',
    owner_id     INT COMMENT '登记人',
    author       VARCHAR(200) COMMENT '作者',
    publish_date DATE,
    remark       VARCHAR(500),
    create_time  DATETIME,
    KEY idx_ach_project (project_id),
    KEY idx_ach_owner (owner_id),
    KEY idx_ach_name (name, type),
    -- 查重范围限定在项目内：不同项目各自产出同名成果是正常情况。
    -- MySQL 唯一索引允许多个 NULL，故未关联项目的独立成果由应用层按登记人查重。
    UNIQUE KEY uk_ach_project_name_type (project_id, name, type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研成果';

DROP TABLE IF EXISTS sys_notice;
CREATE TABLE sys_notice (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    content     VARCHAR(2000),
    publisher   VARCHAR(50),
    create_time DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知公告';

DROP TABLE IF EXISTS sys_log;
CREATE TABLE sys_log (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT,
    username    VARCHAR(50),
    action      VARCHAR(100) COMMENT '操作动作',
    target      VARCHAR(100) COMMENT '操作对象',
    ip          VARCHAR(64),
    create_time DATETIME,
    KEY idx_log_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- 编号流水表：项目编号按「前缀」维度原子自增。
-- 用行锁（UPDATE）而非应用层 synchronized，保证并发审批时不会算出相同流水。
DROP TABLE IF EXISTS sys_seq;
CREATE TABLE sys_seq (
    prefix  VARCHAR(32) NOT NULL COMMENT '编号前缀，如 URP2026-CS-',
    val     INT         NOT NULL COMMENT '当前最大流水',
    PRIMARY KEY (prefix)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='编号流水';
