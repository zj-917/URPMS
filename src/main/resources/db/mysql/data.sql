-- 演示数据（MySQL 版，INSERT IGNORE 幂等）
-- 所有账号初始密码：123456
USE urpms;

-- 演示数据，重复执行不会重复插入
-- 所有账号初始密码：123456

INSERT IGNORE INTO sys_dept (id, name, code) VALUES (1, '计算机学院', 'CS');
INSERT IGNORE INTO sys_dept (id, name, code) VALUES (2, '电子信息学院', 'EE');
INSERT IGNORE INTO sys_dept (id, name, code) VALUES (3, '材料科学与工程学院', 'MSE');

INSERT IGNORE INTO sys_user (id, username, password, real_name, role, dept_id, title, status, create_time) VALUES
 (1, 'admin', '2daceebc4e31654d326ae7889b397ed50ff7e5afff374d1f89525865fd87efe0', '系统管理员', 'ADMIN', NULL, '科研处管理员', 1, '2025-08-20 09:00:00');
INSERT IGNORE INTO sys_user (id, username, password, real_name, role, dept_id, title, status, create_time) VALUES
 (2, 't001', '3d355288f7cf410cf2a8d3dede0ad1e8c1c367d75603d164443f16f00c27e3fb', '张伟', 'TEACHER', 1, '教授', 1, '2025-08-20 09:10:00');
INSERT IGNORE INTO sys_user (id, username, password, real_name, role, dept_id, title, status, create_time) VALUES
 (3, 't002', '5e28632a97cba2482cb4bd6e9dab2f89a9e0856b0882f1fd2be478edd20a8c42', '李娜', 'TEACHER', 1, '副教授', 1, '2025-08-20 09:20:00');
INSERT IGNORE INTO sys_user (id, username, password, real_name, role, dept_id, title, status, create_time) VALUES
 (4, 's001', '5a6b3a4e8c3f44716876d4df86021c9e062f4cc1c2087f5a03db06ebbb96fe99', '王强', 'STUDENT', 1, '硕士研究生', 1, '2025-08-21 10:00:00');
INSERT IGNORE INTO sys_user (id, username, password, real_name, role, dept_id, title, status, create_time) VALUES
 (5, 's002', '934acab0ddb185b29f0b20d59c84a5e9ff919cb8ea6590975d6e956d4f27bc50', '刘洋', 'STUDENT', 1, '本科生', 1, '2025-08-21 10:05:00');
INSERT IGNORE INTO sys_user (id, username, password, real_name, role, dept_id, title, status, create_time) VALUES
 (6, 's003', '3660e37eea8f4e0f0a75164775326f7412c7a8cfc75aa9a7409bc3488f039293', '陈静', 'STUDENT', 2, '博士研究生', 1, '2025-08-21 10:10:00');

-- 演示联系方式（个人中心可修改）
UPDATE sys_user SET email='admin@urpms.edu.cn', phone='0773-5800000' WHERE username='admin';
UPDATE sys_user SET email='zhangwei@urpms.edu.cn', phone='13907730001' WHERE username='t001';
UPDATE sys_user SET email='lina@urpms.edu.cn', phone='13907730002' WHERE username='t002';
UPDATE sys_user SET email='wangqiang@urpms.edu.cn', phone='13907730003' WHERE username='s001';
UPDATE sys_user SET email='liuyang@urpms.edu.cn', phone='13907730004' WHERE username='s002';
UPDATE sys_user SET email='chenjing@urpms.edu.cn', phone='13907730005' WHERE username='s003';

INSERT IGNORE INTO project (id, code, name, type, level, leader_id, teacher_id, dept_id, start_date, end_date, budget_total, status, summary, expected, apply_time, approve_time, finish_time, create_time, update_time) VALUES
 (1, 'URP2025-CS-0001', '面向智慧校园的多模态检索关键技术研究', '应用基础研究', '省级', 4, 2, 1,
  '2025-09-01', '2026-08-31', 80000.00, 'RUNNING',
  '面向校园多源异构数据（文本、图像、音视频）构建统一表征模型，研究跨模态检索与语义对齐方法，并在校园知识服务场景中验证。',
  '发表核心期刊论文 1 篇，申请发明专利 1 项，形成原型系统 1 套。',
  '2025-08-25 14:20:00', '2025-08-30 10:00:00', NULL,
  '2025-08-24 09:00:00', '2025-08-30 10:00:00');
INSERT IGNORE INTO project (id, code, name, type, level, leader_id, teacher_id, dept_id, start_date, end_date, budget_total, status, summary, expected, apply_time, approve_time, finish_time, create_time, update_time) VALUES
 (2, NULL, '基于知识图谱的科研数据治理方法研究', '应用基础研究', '校级', 5, 2, 1,
  '2025-11-01', '2026-10-31', 60000.00, 'PENDING_TEACHER',
  '针对高校科研数据分散、口径不一致的问题，研究基于知识图谱的数据治理框架，实现科研人员、项目、成果的实体对齐与关系抽取。',
  '完成数据治理框架设计与实现，提交技术报告 1 份。',
  '2025-10-20 16:40:00', NULL, NULL,
  '2025-10-18 08:30:00', '2025-10-20 16:40:00');
INSERT IGNORE INTO project (id, code, name, type, level, leader_id, teacher_id, dept_id, start_date, end_date, budget_total, status, summary, expected, apply_time, approve_time, finish_time, create_time, update_time) VALUES
 (3, NULL, '柔性可穿戴传感器件设计与制备', '技术开发', '国家级', 6, 3, 2,
  '2025-11-15', '2027-11-14', 120000.00, 'PENDING_ADMIN',
  '设计基于柔性基底的应变传感器件，研究敏感层材料配比与封装工艺对灵敏度、迟滞特性的影响。',
  '完成器件样品 3 批次，形成工艺规范 1 份，申请发明专利 1 项。',
  '2025-10-10 11:15:00', NULL, NULL,
  '2025-10-08 15:00:00', '2025-10-12 09:20:00');
INSERT IGNORE INTO project (id, code, name, type, level, leader_id, teacher_id, dept_id, start_date, end_date, budget_total, status, summary, expected, apply_time, approve_time, finish_time, create_time, update_time) VALUES
 (4, 'URP2024-CS-0004', '面向教学的轻量级实验数据平台', '应用开发', '校级', 4, 3, 1,
  '2024-10-01', '2025-09-30', 30000.00, 'FINISHED',
  '为本科实验课程搭建轻量级数据采集与展示平台，支持实验数据在线记录、班级汇总与结果比对。',
  '平台上线并在 2 门课程中试用，覆盖学生 120 人。',
  '2024-09-10 09:00:00', '2024-09-20 14:00:00', '2025-09-28 16:00:00',
  '2024-09-08 09:00:00', '2025-09-28 16:00:00');
INSERT IGNORE INTO project (id, code, name, type, level, leader_id, teacher_id, dept_id, start_date, end_date, budget_total, status, summary, expected, apply_time, approve_time, finish_time, create_time, update_time) VALUES
 (5, NULL, '区块链存证的科研成果溯源机制', '应用基础研究', '校级', 5, 2, 1,
  '2025-10-01', '2026-09-30', 45000.00, 'REJECTED',
  '研究科研成果上链存证的关键机制，解决成果归属与时间戳可信问题。',
  '完成机制设计与仿真验证。',
  '2025-09-15 10:00:00', NULL, NULL,
  '2025-09-12 10:00:00', '2025-09-18 11:00:00');
INSERT IGNORE INTO project (id, code, name, type, level, leader_id, teacher_id, dept_id, start_date, end_date, budget_total, status, summary, expected, apply_time, approve_time, finish_time, create_time, update_time) VALUES
 (6, 'URP2025-MSE-0006', '高性能陶瓷基复合材料界面调控', '基础研究', '省级', 6, 3, 3,
  '2025-03-01', '2026-02-28', 90000.00, 'PENDING_FINISH',
  '研究陶瓷基复合材料纤维与基体界面层的成分梯度设计，提升材料高温力学性能。',
  '完成界面调控工艺，发表 SCI 论文 1 篇。',
  '2025-02-10 09:30:00', '2025-02-20 15:00:00', NULL,
  '2025-02-08 09:00:00', '2026-01-20 10:00:00');

INSERT IGNORE INTO project_member (id, project_id, user_id, member_role) VALUES (1, 1, 5, '参与人');
INSERT IGNORE INTO project_member (id, project_id, user_id, member_role) VALUES (2, 1, 6, '参与人');
INSERT IGNORE INTO project_member (id, project_id, user_id, member_role) VALUES (3, 4, 5, '参与人');

INSERT IGNORE INTO project_node (id, project_id, name, plan_date, actual_date, progress, done, remark) VALUES
 (1, 1, '需求调研与数据采集', '2025-10-31', '2025-10-28', 100, 1, '完成 3 个学院的数据采集');
INSERT IGNORE INTO project_node (id, project_id, name, plan_date, actual_date, progress, done, remark) VALUES
 (2, 1, '模型设计与原型实现', '2026-02-28', NULL, 60, 0, '多模态编码器已完成，检索模块调试中');
INSERT IGNORE INTO project_node (id, project_id, name, plan_date, actual_date, progress, done, remark) VALUES
 (3, 1, '系统集成与场景验证', '2026-06-30', NULL, 0, 0, NULL);
INSERT IGNORE INTO project_node (id, project_id, name, plan_date, actual_date, progress, done, remark) VALUES
 (4, 6, '材料制备与表征', '2025-08-31', '2025-08-25', 100, 1, '完成 3 批次样品');
INSERT IGNORE INTO project_node (id, project_id, name, plan_date, actual_date, progress, done, remark) VALUES
 (5, 6, '性能测试与论文撰写', '2026-01-31', '2026-01-15', 100, 1, '论文已投出');

INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (1, 1, '指导教师审核', 2, '张伟', 'PASS', '选题有价值，研究方案可行，同意上报。', '2025-08-28 10:20:00');
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (2, 1, '科研处终审', 1, '系统管理员', 'PASS', '材料齐全，准予立项，经费按预算执行。', '2025-08-30 10:00:00');
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (3, 4, '指导教师审核', 3, '李娜', 'PASS', '面向教学需求，同意。', '2024-09-18 09:40:00');
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (4, 4, '科研处终审', 1, '系统管理员', 'PASS', '同意立项。', '2024-09-20 14:00:00');
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (5, 5, '指导教师审核', 2, '张伟', 'REJECT', '研究内容与已有校级项目重复度较高，建议调整切入点后重新申报。', '2025-09-18 11:00:00');
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (6, 3, '指导教师审核', 3, '李娜', 'PASS', '方案成熟，建议优先支持。', '2025-10-12 09:20:00');
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (7, 6, '指导教师审核', 3, '李娜', 'PASS', '中期进展良好。', '2025-02-18 10:00:00');
-- 补齐各项目的“提交申报”、项目 6 的终审与结题申请，保证演示时审批轨迹完整
INSERT IGNORE INTO approval_record (id, project_id, node, approver_id, approver_name, result, opinion, create_time) VALUES
 (8, 1, '提交申报', 4, '王强', 'SUBMIT', '提交申报材料', '2025-08-25 14:20:00'),
 (9, 2, '提交申报', 5, '刘洋', 'SUBMIT', '提交申报材料', '2025-10-20 16:40:00'),
 (10, 3, '提交申报', 6, '陈静', 'SUBMIT', '提交申报材料', '2025-10-10 11:15:00'),
 (11, 4, '提交申报', 4, '王强', 'SUBMIT', '提交申报材料', '2024-09-10 09:00:00'),
 (12, 5, '提交申报', 5, '刘洋', 'SUBMIT', '提交申报材料', '2025-09-15 10:00:00'),
 (13, 6, '提交申报', 6, '陈静', 'SUBMIT', '提交申报材料', '2025-02-10 09:30:00'),
 (14, 6, '科研处终审', 1, '系统管理员', 'PASS', '材料齐全，准予立项。', '2025-02-20 15:00:00'),
 (15, 6, '申请结题', 6, '陈静', 'SUBMIT', '提交结题申请', '2026-01-20 10:00:00');

INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (1, 1, '设备费', 20000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (2, 1, '材料费', 15000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (3, 1, '差旅费', 10000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (4, 1, '劳务费', 25000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (5, 1, '其他', 10000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (6, 4, '设备费', 8000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (7, 4, '材料费', 5000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (8, 4, '差旅费', 4000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (9, 4, '劳务费', 10000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (10, 4, '其他', 3000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (11, 6, '设备费', 30000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (12, 6, '材料费', 35000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (13, 6, '差旅费', 8000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (14, 6, '劳务费', 12000.00);
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES (15, 6, '其他', 5000.00);
-- 项目 2、3、5 的预算明细，与 project.budget_total 保持一致（60000 / 120000 / 45000）
INSERT IGNORE INTO fund_budget (id, project_id, subject, amount) VALUES
 (16, 2, '设备费', 20000.00),
 (17, 2, '材料费', 15000.00),
 (18, 2, '差旅费', 8000.00),
 (19, 2, '劳务费', 12000.00),
 (20, 2, '其他', 5000.00),
 (21, 3, '设备费', 50000.00),
 (22, 3, '材料费', 40000.00),
 (23, 3, '差旅费', 10000.00),
 (24, 3, '劳务费', 15000.00),
 (25, 3, '其他', 5000.00),
 (26, 5, '设备费', 15000.00),
 (27, 5, '材料费', 12000.00),
 (28, 5, '差旅费', 6000.00),
 (29, 5, '劳务费', 9000.00),
 (30, 5, '其他', 3000.00);

INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (1, 1, '设备费', 18600.00, '2025-10-12', '采购 GPU 工作站一台', 'APPROVED', 4, '2025-10-12 15:20:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (2, 1, '材料费', 7200.00, '2025-11-03', '实验用硬盘与数据标注耗材', 'APPROVED', 4, '2025-11-03 09:40:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (3, 1, '差旅费', 4300.00, '2025-12-18', '参加全国多媒体技术会议', 'APPROVED', 5, '2025-12-18 20:10:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (4, 1, '劳务费', 12000.00, '2026-01-05', '研究生助研补助（3 人 × 4 个月）', 'APPROVED', 4, '2026-01-05 11:00:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (5, 4, '设备费', 7600.00, '2024-10-20', '采购实验数据采集终端', 'APPROVED', 4, '2024-10-20 14:30:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (6, 4, '材料费', 4800.00, '2024-11-15', '平台部署所需存储与耗材', 'APPROVED', 4, '2024-11-15 10:00:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (7, 4, '差旅费', 3200.00, '2025-03-12', '教学研讨会差旅', 'APPROVED', 5, '2025-03-12 18:00:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (8, 4, '劳务费', 9000.00, '2025-06-30', '学生助研补助', 'APPROVED', 4, '2025-06-30 16:00:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (9, 6, '设备费', 28500.00, '2025-04-10', '高温烧结炉改造', 'APPROVED', 6, '2025-04-10 09:00:00');
INSERT IGNORE INTO fund_expense (id, project_id, subject, amount, expense_date, reason, status, operator_id, create_time) VALUES
 (10, 6, '材料费', 31200.00, '2025-07-22', '陶瓷粉体与纤维预制体', 'APPROVED', 6, '2025-07-22 13:30:00');

INSERT IGNORE INTO achievement (id, name, type, level, project_id, owner_id, author, publish_date, remark, create_time) VALUES
 (1, '面向校园场景的多模态检索原型系统', '软件著作权', '校级', 1, 4, '王强、刘洋', '2025-12-20', '已提交软著申请材料', '2025-12-20 10:00:00');
INSERT IGNORE INTO achievement (id, name, type, level, project_id, owner_id, author, publish_date, remark, create_time) VALUES
 (2, '轻量级实验数据平台 V1.0', '软件著作权', '校级', 4, 4, '王强', '2025-08-15', '已获登记号', '2025-08-15 10:00:00');
INSERT IGNORE INTO achievement (id, name, type, level, project_id, owner_id, author, publish_date, remark, create_time) VALUES
 (3, '陶瓷基复合材料界面梯度设计方法', '发明专利', '省级', 6, 6, '陈静、李娜', '2025-11-30', '实审阶段', '2025-11-30 15:00:00');
INSERT IGNORE INTO achievement (id, name, type, level, project_id, owner_id, author, publish_date, remark, create_time) VALUES
 (4, '跨模态语义对齐的轻量化方法', '期刊论文', '核心期刊', 1, 4, '王强、张伟', '2026-01-18', '已录用', '2026-01-18 09:00:00');

INSERT IGNORE INTO sys_notice (id, title, content, publisher, create_time) VALUES
 (1, '2025 年度校级科研项目申报通知', '本年度校级科研项目申报窗口为 10 月 8 日至 10 月 31 日，请各学院组织学生与指导教师按时提交申报材料，逾期系统将不再接收。', '系统管理员', '2025-10-08 08:00:00');
INSERT IGNORE INTO sys_notice (id, title, content, publisher, create_time) VALUES
 (2, '科研经费报销规范调整说明', '自 2025 年 11 月起，设备费单笔超过 2 万元需附比价材料；劳务费需提供发放明细表。请在系统中登记支出时一并上传附件。', '系统管理员', '2025-11-01 09:00:00');
