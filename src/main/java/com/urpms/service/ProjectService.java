package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.urpms.auth.SessionUser;
import com.urpms.common.BizException;
import com.urpms.common.Validate;
import com.urpms.dto.ProjectForm;
import com.urpms.dto.ProjectQuery;
import com.urpms.entity.Achievement;
import com.urpms.entity.ApprovalRecord;
import com.urpms.entity.FundBudget;
import com.urpms.entity.FundExpense;
import com.urpms.entity.Project;
import com.urpms.entity.ProjectMember;
import com.urpms.entity.ProjectNode;
import com.urpms.entity.SysDept;
import com.urpms.entity.SysUser;
import com.urpms.enums.ProjectStatus;
import com.urpms.mapper.AchievementMapper;
import com.urpms.mapper.ApprovalRecordMapper;
import com.urpms.mapper.FundBudgetMapper;
import com.urpms.mapper.FundExpenseMapper;
import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.ProjectMemberMapper;
import com.urpms.mapper.ProjectNodeMapper;
import com.urpms.mapper.SysDeptMapper;
import com.urpms.mapper.SysSeqMapper;
import com.urpms.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目主业务：申报、状态流转、进度、成员。
 * 所有状态迁移都经固定分支校验，禁止绕开接口直接改状态。
 */
@Service
public class ProjectService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper memberMapper;
    private final ProjectNodeMapper nodeMapper;
    private final ApprovalRecordMapper approvalMapper;
    private final FundBudgetMapper budgetMapper;
    private final FundExpenseMapper expenseMapper;
    private final AchievementMapper achievementMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysSeqMapper seqMapper;
    private final BudgetWriter budgetWriter;
    private final FundService fundService;
    private final SystemService systemService;

    public ProjectService(ProjectMapper projectMapper, ProjectMemberMapper memberMapper,
                          ProjectNodeMapper nodeMapper, ApprovalRecordMapper approvalMapper,
                          FundBudgetMapper budgetMapper, FundExpenseMapper expenseMapper,
                          AchievementMapper achievementMapper, SysUserMapper userMapper,
                          SysDeptMapper deptMapper, SysSeqMapper seqMapper,
                          BudgetWriter budgetWriter, FundService fundService,
                          SystemService systemService) {
        this.projectMapper = projectMapper;
        this.memberMapper = memberMapper;
        this.nodeMapper = nodeMapper;
        this.approvalMapper = approvalMapper;
        this.budgetMapper = budgetMapper;
        this.expenseMapper = expenseMapper;
        this.achievementMapper = achievementMapper;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.seqMapper = seqMapper;
        this.budgetWriter = budgetWriter;
        this.fundService = fundService;
        this.systemService = systemService;
    }

    // ---------------- 查询 ----------------

    public Page<Project> page(ProjectQuery q, SessionUser user) {
        QueryWrapper<Project> w = new QueryWrapper<>();
        applyVisibility(w, user);

        if (StringUtils.hasText(q.getKeyword())) {
            String keyword = q.getKeyword().trim();
            w.and(x -> x.like("name", keyword).or().like("code", keyword));
        }
        if (StringUtils.hasText(q.getStatus())) {
            w.eq("status", q.getStatus());
        }
        if (StringUtils.hasText(q.getType())) {
            w.eq("type", q.getType());
        }
        if (q.getDeptId() != null) {
            w.eq("dept_id", q.getDeptId());
        }
        String scope = q.getScope();
        if ("mine".equals(scope)) {
            w.eq("leader_id", user.getId());
        } else if ("joined".equals(scope)) {
            w.inSql("id", "select project_id from project_member where user_id = " + user.getId());
        } else if ("guided".equals(scope)) {
            if (!user.isTeacher()) {
                throw new BizException(403, "只有教师可以查看本人指导的项目");
            }
            w.eq("teacher_id", user.getId());
        } else if ("todo".equals(scope)) {
            applyTodoCondition(w, user);
        }
        w.orderByDesc("update_time");

        int pageNum = q.getPageNum() == null ? 1 : Math.max(1, q.getPageNum());
        int pageSize = q.getPageSize() == null ? 10 : Math.min(100, Math.max(1, q.getPageSize()));
        Page<Project> page = projectMapper.selectPage(new Page<>(pageNum, pageSize), w);
        enrich(page.getRecords());
        return page;
    }

    public Project detail(Integer id, SessionUser user) {
        Project p = requireVisible(id, user);
        enrich(Collections.singletonList(p));
        return p;
    }

    public List<ApprovalRecord> approvals(Integer projectId) {
        return approvalMapper.selectList(new QueryWrapper<ApprovalRecord>()
                .eq("project_id", projectId).orderByAsc("create_time"));
    }

    public List<ProjectNode> nodes(Integer projectId) {
        return nodeMapper.selectList(new QueryWrapper<ProjectNode>()
                .eq("project_id", projectId).orderByAsc("id"));
    }

    public List<ProjectMember> members(Integer projectId) {
        List<ProjectMember> list = memberMapper.selectList(new QueryWrapper<ProjectMember>()
                .eq("project_id", projectId).orderByAsc("id"));
        for (ProjectMember m : list) {
            SysUser u = userMapper.selectById(m.getUserId());
            m.setUserName(u == null ? "" : u.getRealName());
        }
        return list;
    }

    /** 当前用户可见的项目 ID 集合（报表统计复用同一口径）。 */
    public List<Integer> visibleProjectIds(SessionUser user) {
        QueryWrapper<Project> w = new QueryWrapper<>();
        w.select("id");
        applyVisibility(w, user);
        return projectMapper.selectList(w).stream().map(Project::getId).collect(Collectors.toList());
    }

    /** 待办数量与 scope=todo 的列表口径完全一致。 */
    public long todoCount(SessionUser user) {
        QueryWrapper<Project> w = new QueryWrapper<>();
        applyVisibility(w, user);
        applyTodoCondition(w, user);
        return projectMapper.selectCount(w);
    }

    // ---------------- 申报与编辑 ----------------

    @Transactional
    public Integer save(ProjectForm f, SessionUser user) {
        if (f.getId() == null) {
            if (!user.isStudent()) {
                throw new BizException("只有学生可以申报项目");
            }
            Project p = new Project();
            applyForm(p, f);
            p.setLeaderId(user.getId());
            // 学院固定为申报人学籍所在学院，不接受前端指定，避免把项目挂到其他学院
            // 导致学院统计与编号前缀（URP+年+学院代码）失真
            p.setDeptId(user.getDeptId() != null ? user.getDeptId() : f.getDeptId());
            validateDept(p.getDeptId());
            p.setStatus(ProjectStatus.DRAFT.name());
            p.setBudgetTotal(BigDecimal.ZERO);
            p.setCreateTime(LocalDateTime.now());
            p.setUpdateTime(LocalDateTime.now());
            projectMapper.insert(p);
            saveMembers(p.getId(), f.getMemberIds(), p.getLeaderId());
            saveBudgets(p.getId(), f.getBudgets());
            systemService.log(user, "申报项目", "项目 #" + p.getId() + " " + p.getName());
            return p.getId();
        }

        Project p = requireOwn(f.getId(), user);
        if (!canEdit(p.getStatus())) {
            throw new BizException("当前状态（" + ProjectStatus.textOf(p.getStatus()) + "）不允许修改申报材料");
        }
        applyForm(p, f);
        validateDept(p.getDeptId());
        p.setUpdateTime(LocalDateTime.now());
        projectMapper.updateById(p);
        if (f.getMemberIds() != null) {
            memberMapper.delete(new QueryWrapper<ProjectMember>().eq("project_id", p.getId()));
            saveMembers(p.getId(), f.getMemberIds(), p.getLeaderId());
        }
        if (f.getBudgets() != null) {
            saveBudgets(p.getId(), f.getBudgets());
        }
        systemService.log(user, "修改申报材料", "项目 #" + p.getId() + " " + p.getName());
        return p.getId();
    }

    private boolean canEdit(String status) {
        return ProjectStatus.DRAFT.name().equals(status) || ProjectStatus.REJECTED.name().equals(status);
    }

    @Transactional
    public void submit(Integer id, SessionUser user) {
        Project p = requireOwn(id, user);
        if (!canEdit(p.getStatus())) {
            throw new BizException("只有草稿或已驳回的项目可以提交");
        }
        if (!StringUtils.hasText(p.getSummary())) {
            throw new BizException("请填写研究内容摘要后再提交");
        }
        if (p.getTeacherId() == null) {
            throw new BizException("请选择指导教师");
        }
        validateTeacher(p.getTeacherId());
        if (p.getStartDate() == null || p.getEndDate() == null || p.getEndDate().isBefore(p.getStartDate())) {
            throw new BizException("请填写正确的项目起止日期");
        }
        // 结束日期已过仍允许提交，会产生一个无法登记支出（支出日期不得晚于今天）
        // 且无法推进的僵尸项目，因此在提交环节直接拦下
        if (p.getEndDate().isBefore(LocalDate.now())) {
            throw new BizException("项目结束日期已过，无法提交申报");
        }

        List<FundBudget> budgets = budgetMapper.selectList(new QueryWrapper<FundBudget>()
                .eq("project_id", id).orderByAsc("id"));
        if (budgets.isEmpty()) {
            throw new BizException("请先填写经费预算，预算总额需大于 0");
        }
        Set<String> subjects = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (FundBudget b : budgets) {
            if (!StringUtils.hasText(b.getSubject())) {
                throw new BizException("预算科目不能为空");
            }
            if (!subjects.add(b.getSubject())) {
                throw new BizException("预算科目「" + b.getSubject() + "」重复，请合并后再提交");
            }
            if (b.getAmount() == null || b.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException("科目「" + b.getSubject() + "」的预算金额必须大于 0");
            }
            total = total.add(b.getAmount());
        }
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("请先填写经费预算，预算总额需大于 0");
        }

        String from = p.getStatus();
        LocalDateTime now = LocalDateTime.now();
        // 状态迁移用条件更新（compare-and-set）：只有当前状态仍是 from 才更新，
        // 并发重复点击时只有一个请求能成功，避免刷出多条相同审批记录
        int rows = projectMapper.update(null, new UpdateWrapper<Project>()
                .eq("id", id).eq("status", from)
                .set("status", ProjectStatus.PENDING_TEACHER.name())
                .set("budget_total", total)
                .set("apply_time", now)
                .set("update_time", now));
        if (rows == 0) {
            throw new BizException("项目状态已变化，请刷新后重试");
        }
        writeApproval(p, "提交申报", user, "SUBMIT", "提交申报材料");
        systemService.log(user, "提交申报", "项目 #" + p.getId() + " " + p.getName());
    }

    // ---------------- 审批 ----------------

    @Transactional
    public void approve(Integer id, String result, String opinion, SessionUser user) {
        if (!"PASS".equals(result) && !"REJECT".equals(result)) {
            throw new BizException("审批结果不合法，只能是 PASS 或 REJECT");
        }
        Validate.maxLen(opinion, 500, "审批意见");
        Project p = projectMapper.selectById(id);
        if (p == null) {
            throw new BizException("项目不存在");
        }
        boolean pass = "PASS".equals(result);
        if (!pass && !StringUtils.hasText(opinion)) {
            throw new BizException("驳回必须填写审批意见");
        }

        String from = p.getStatus();
        String to;
        String node;
        LocalDateTime now = LocalDateTime.now();
        UpdateWrapper<Project> uw = new UpdateWrapper<>();
        uw.eq("id", id).eq("status", from);

        if (ProjectStatus.PENDING_TEACHER.name().equals(from)) {
            SysUser teacher = p.getTeacherId() == null ? null : userMapper.selectById(p.getTeacherId());
            // 指导教师可用 = 仍是在职教师且不是负责人本人
            boolean teacherAvailable = teacher != null
                    && "TEACHER".equals(teacher.getRole())
                    && teacher.getStatus() != null && teacher.getStatus() == 1
                    && !teacher.getId().equals(p.getLeaderId());
            node = "指导教师审核";
            if (teacherAvailable) {
                if (!user.isTeacher()) {
                    throw new BizException("当前环节需由指导教师审核");
                }
                if (!user.getId().equals(p.getTeacherId())) {
                    throw new BizException("只能审核自己指导的项目");
                }
                if (user.getId().equals(p.getLeaderId())) {
                    throw new BizException("不能审核本人主持的项目");
                }
            } else {
                // 指导教师被停用、改角色或已无法履职时，由科研处代办，
                // 否则项目会永久卡在待审核（教师审不了，管理员也不允许在本环节操作）
                if (!user.isAdmin()) {
                    throw new BizException("指导教师已不可用，请联系科研处处理");
                }
                node = "指导教师审核（管理员代办）";
            }
            to = pass ? ProjectStatus.PENDING_ADMIN.name() : ProjectStatus.REJECTED.name();
        } else if (ProjectStatus.PENDING_ADMIN.name().equals(from)) {
            if (!user.isAdmin()) {
                throw new BizException("当前环节需由科研处管理员审批");
            }
            to = pass ? ProjectStatus.RUNNING.name() : ProjectStatus.REJECTED.name();
            if (pass) {
                uw.set("approve_time", now);
            }
            node = "科研处终审";
        } else if (ProjectStatus.PENDING_FINISH.name().equals(from)) {
            if (!user.isAdmin()) {
                throw new BizException("结题确认需由科研处管理员操作");
            }
            if (pass) {
                List<ProjectNode> nodes = nodes(id);
                if (nodes.isEmpty()) {
                    throw new BizException("项目没有里程碑节点，无法确认结题");
                }
                if (nodes.stream().anyMatch(n -> n.getDone() == null || n.getDone() != 1)) {
                    throw new BizException("仍有未完成的里程碑节点，无法确认结题");
                }
                // 结题确认前复核待审支出，防止通过其他路径留下无法处理的记录
                if (fundService.pendingCount(id) > 0) {
                    throw new BizException("存在待审批支出，无法确认结题");
                }
                uw.set("finish_time", now);
            }
            to = pass ? ProjectStatus.FINISHED.name() : ProjectStatus.RUNNING.name();
            node = "结题确认";
        } else {
            throw new BizException("当前状态（" + ProjectStatus.textOf(p.getStatus()) + "）不在可审批环节");
        }

        uw.set("status", to).set("update_time", now);
        if (projectMapper.update(null, uw) == 0) {
            throw new BizException("项目状态已变化，请刷新后重试");
        }
        // 立项通过后取号：此时已持有该行锁，并发请求会停在条件更新处并被拒绝
        if (ProjectStatus.PENDING_ADMIN.name().equals(from) && pass && !StringUtils.hasText(p.getCode())) {
            projectMapper.update(null, new UpdateWrapper<Project>()
                    .eq("id", id).set("code", nextCode(p)));
        }
        writeApproval(p, node, user, pass ? "PASS" : "REJECT", opinion);
        systemService.log(user, pass ? "审批通过" : "审批驳回",
                "项目 #" + p.getId() + " " + p.getName());
    }

    @Transactional
    public void applyFinish(Integer id, SessionUser user) {
        Project p = requireOwn(id, user);
        if (!ProjectStatus.RUNNING.name().equals(p.getStatus())) {
            throw new BizException("只有执行中的项目可以申请结题");
        }
        List<ProjectNode> nodes = nodes(id);
        if (nodes.isEmpty()) {
            throw new BizException("请先建立至少一个里程碑节点，再申请结题");
        }
        if (nodes.stream().anyMatch(n -> n.getDone() == null || n.getDone() != 1)) {
            throw new BizException("仍有未完成的里程碑节点，不能申请结题");
        }
        // 待审支出必须在结题前处理完，否则结题后既不能审批也不能删除
        long pending = fundService.pendingCount(id);
        if (pending > 0) {
            throw new BizException("存在 " + pending + " 笔待审批支出，请先完成审批或删除后再申请结题");
        }
        int rows = projectMapper.update(null, new UpdateWrapper<Project>()
                .eq("id", id).eq("status", ProjectStatus.RUNNING.name())
                .set("status", ProjectStatus.PENDING_FINISH.name())
                .set("update_time", LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException("项目状态已变化，请刷新后重试");
        }
        writeApproval(p, "申请结题", user, "SUBMIT", "提交结题申请");
        systemService.log(user, "申请结题", "项目 #" + p.getId() + " " + p.getName());
    }

    /**
     * 撤销结题申请：负责人发现支出或材料有误时可自行撤回，
     * 不必再请管理员驳回，状态回到执行中后即可继续调整。
     */
    @Transactional
    public void cancelFinish(Integer id, SessionUser user) {
        Project p = requireOwn(id, user);
        if (!ProjectStatus.PENDING_FINISH.name().equals(p.getStatus())) {
            throw new BizException("只有待结题的项目可以撤销结题申请");
        }
        int rows = projectMapper.update(null, new UpdateWrapper<Project>()
                .eq("id", id).eq("status", ProjectStatus.PENDING_FINISH.name())
                .set("status", ProjectStatus.RUNNING.name())
                .set("update_time", LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException("项目状态已变化，请刷新后重试");
        }
        writeApproval(p, "撤销结题申请", user, "CANCEL", "负责人撤回结题申请");
        systemService.log(user, "撤销结题申请", "项目 #" + p.getId() + " " + p.getName());
    }

    @Transactional
    public void terminate(Integer id, String opinion, SessionUser user) {
        if (!user.isAdmin()) {
            throw new BizException("只有科研处管理员可以终止项目");
        }
        Validate.maxLen(opinion, 500, "终止原因");
        if (!StringUtils.hasText(opinion)) {
            throw new BizException("请填写终止原因");
        }
        Project p = projectMapper.selectById(id);
        if (p == null) {
            throw new BizException("项目不存在");
        }
        if (!ProjectStatus.RUNNING.name().equals(p.getStatus())) {
            throw new BizException("只有执行中的项目可以终止");
        }
        int rows = projectMapper.update(null, new UpdateWrapper<Project>()
                .eq("id", id).eq("status", ProjectStatus.RUNNING.name())
                .set("status", ProjectStatus.TERMINATED.name())
                .set("update_time", LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException("项目状态已变化，请刷新后重试");
        }
        // 终止是不可逆动作：同步驳回待审支出，避免留下既不能审批也不能删除的记录
        fundService.closePendingExpenses(id, user, "项目已终止，待审支出自动驳回");
        writeApproval(p, "项目终止", user, "TERMINATE", opinion);
        systemService.log(user, "终止项目", "项目 #" + p.getId() + " " + p.getName());
    }

    @Transactional
    public void remove(Integer id, SessionUser user) {
        Project p = requireOwn(id, user);
        if (!canEdit(p.getStatus())) {
            throw new BizException("只有草稿或已驳回的项目可以删除");
        }
        // 成果保留，但解除与将删除项目的关联，避免指向一条已不可见的记录
        UpdateWrapper<Achievement> clearAchievement = new UpdateWrapper<>();
        clearAchievement.eq("project_id", id).set("project_id", null);
        achievementMapper.update(null, clearAchievement);

        // 逻辑删除：项目本身置 deleted=1，节点/预算/审批记录保留，供事后追溯。
        // MyBatis-Plus 会自动在所有查询中过滤 deleted=1，业务表现与物理删除一致。
        projectMapper.deleteById(id);
        systemService.log(user, "删除项目", "项目 #" + id + " " + p.getName());
    }

    // ---------------- 进度节点 ----------------

    @Transactional
    public void saveNode(ProjectNode node, SessionUser user) {
        Project p = requireOwn(node.getProjectId(), user);
        requireNodeWritable(p);

        String name = Validate.trimToNull(node.getName());
        if (name == null) {
            throw new BizException("节点名称不能为空");
        }
        Validate.maxLen(name, 80, "节点名称");
        Validate.maxLen(node.getRemark(), 500, "节点备注");
        if (node.getProgress() != null && (node.getProgress() < 0 || node.getProgress() > 100)) {
            throw new BizException("进度需在 0 到 100 之间");
        }
        if (node.getDone() != null && node.getDone() != 0 && node.getDone() != 1) {
            throw new BizException("完成状态只能是 0 或 1");
        }

        int progress = node.getProgress() == null ? 0 : node.getProgress();
        int done = node.getDone() == null ? 0 : node.getDone();
        // 完成与进度保持一致：已完成 => 100%，100% => 自动完成，并补齐实际完成日期
        if (done == 1 || progress == 100) {
            done = 1;
            progress = 100;
            if (node.getActualDate() == null) {
                node.setActualDate(LocalDate.now());
            }
        }
        node.setName(name);
        node.setProgress(progress);
        node.setDone(done);

        if (node.getId() == null) {
            nodeMapper.insert(node);
        } else {
            ProjectNode db = nodeMapper.selectById(node.getId());
            if (db == null || !db.getProjectId().equals(node.getProjectId())) {
                throw new BizException("节点不存在");
            }
            nodeMapper.updateById(node);
        }
    }

    @Transactional
    public void removeNode(Integer nodeId, Integer projectId, SessionUser user) {
        Project p = requireOwn(projectId, user);
        requireNodeWritable(p);
        ProjectNode db = nodeMapper.selectById(nodeId);
        if (db == null || !db.getProjectId().equals(projectId)) {
            throw new BizException("节点不存在");
        }
        nodeMapper.deleteById(nodeId);
    }

    private void requireNodeWritable(Project p) {
        if (!ProjectStatus.DRAFT.name().equals(p.getStatus())
                && !ProjectStatus.RUNNING.name().equals(p.getStatus())) {
            throw new BizException("当前状态（" + ProjectStatus.textOf(p.getStatus())
                    + "）不可变更进度，只有草稿或执行中的项目可以维护节点");
        }
    }

    // ---------------- 内部工具 ----------------

    private void applyTodoCondition(QueryWrapper<Project> w, SessionUser user) {
        if (user.isAdmin()) {
            w.in("status", ProjectStatus.PENDING_ADMIN.name(), ProjectStatus.PENDING_FINISH.name());
        } else if (user.isTeacher()) {
            w.eq("teacher_id", user.getId()).eq("status", ProjectStatus.PENDING_TEACHER.name());
        } else {
            w.eq("leader_id", user.getId())
                    .in("status", ProjectStatus.DRAFT.name(), ProjectStatus.REJECTED.name());
        }
    }

    private void applyVisibility(QueryWrapper<Project> w, SessionUser user) {
        if (user.isAdmin()) {
            return;
        }
        String memberSql = "select project_id from project_member where user_id = " + user.getId();
        if (user.isTeacher()) {
            w.and(x -> x.eq("leader_id", user.getId())
                    .or().eq("teacher_id", user.getId())
                    .or().inSql("id", memberSql));
        } else {
            w.and(x -> x.eq("leader_id", user.getId()).or().inSql("id", memberSql));
        }
    }

    private Project requireVisible(Integer id, SessionUser user) {
        Project p = projectMapper.selectById(id);
        if (p == null) {
            throw new BizException("项目不存在");
        }
        if (user.isAdmin()) {
            return p;
        }
        boolean visible = user.getId().equals(p.getLeaderId())
                || (user.isTeacher() && user.getId().equals(p.getTeacherId()))
                || memberMapper.selectCount(new QueryWrapper<ProjectMember>()
                .eq("project_id", id).eq("user_id", user.getId())) > 0;
        if (!visible) {
            throw new BizException(403, "无权查看该项目");
        }
        return p;
    }

    /**
     * 申报类操作（改材料、提交、维护节点、申请结题、删除草稿）只允许负责人本人。
     * 管理员不参与申报，其职责是审批与终止，由 approve/terminate 单独鉴权，
     * 避免"管理员代填代提"抹掉申报责任人与审批轨迹的对应关系。
     */
    private Project requireOwn(Integer id, SessionUser user) {
        Project p = projectMapper.selectById(id);
        if (p == null) {
            throw new BizException("项目不存在");
        }
        if (!user.getId().equals(p.getLeaderId())) {
            throw new BizException(403, "只有项目负责人可以执行该操作");
        }
        return p;
    }

    private void applyForm(Project p, ProjectForm f) {
        String name = Validate.trimToNull(f.getName());
        String type = Validate.trimToNull(f.getType());
        if (name == null) {
            throw new BizException("项目名称不能为空");
        }
        if (type == null) {
            throw new BizException("请选择项目类型");
        }
        Validate.maxLen(name, 120, "项目名称");
        Validate.maxLen(type, 30, "项目类型");
        Validate.maxLen(f.getLevel(), 30, "项目级别");
        Validate.maxLen(f.getSummary(), 2000, "研究内容");
        Validate.maxLen(f.getExpected(), 1000, "预期成果");
        if (f.getStartDate() != null && f.getEndDate() != null
                && f.getEndDate().isBefore(f.getStartDate())) {
            throw new BizException("结束日期不能早于开始日期");
        }
        if (f.getTeacherId() != null) {
            validateTeacher(f.getTeacherId());
        }
        p.setName(name);
        p.setType(type);
        p.setLevel(Validate.trimToNull(f.getLevel()));
        // 未传指导教师时保留原值：前端下拉只含在职教师，教师停用后若整表保存
        // 会把 teacherId 置空，导致后续提交报"请选择指导教师"且用户无从察觉
        if (f.getTeacherId() != null) {
            p.setTeacherId(f.getTeacherId());
        }
        p.setStartDate(f.getStartDate());
        p.setEndDate(f.getEndDate());
        p.setSummary(Validate.trimToNull(f.getSummary()));
        p.setExpected(Validate.trimToNull(f.getExpected()));
    }

    private void validateTeacher(Integer teacherId) {
        SysUser teacher = userMapper.selectById(teacherId);
        if (teacher == null || !"TEACHER".equals(teacher.getRole())
                || teacher.getStatus() == null || teacher.getStatus() == 0) {
            throw new BizException("请选择正常状态的教师作为指导教师");
        }
    }

    private void validateDept(Integer deptId) {
        if (deptId == null) {
            return;
        }
        SysDept dept = deptMapper.selectById(deptId);
        if (dept == null) {
            throw new BizException("所属学院不存在");
        }
    }

    private void saveMembers(Integer projectId, List<Integer> memberIds, Integer leaderId) {
        if (memberIds == null || memberIds.isEmpty()) {
            return;
        }
        Set<Integer> unique = new LinkedHashSet<>();
        for (Integer uid : memberIds) {
            if (uid == null || uid.equals(leaderId)) {
                continue;
            }
            unique.add(uid);
        }
        if (unique.isEmpty()) {
            return;
        }
        if (unique.size() > 20) {
            throw new BizException("参与成员最多 20 人");
        }
        Map<Integer, SysUser> users = new HashMap<>();
        for (SysUser u : userMapper.selectBatchIds(unique)) {
            users.put(u.getId(), u);
        }
        for (Integer uid : unique) {
            SysUser u = users.get(uid);
            if (u == null || !"STUDENT".equals(u.getRole())
                    || u.getStatus() == null || u.getStatus() == 0) {
                throw new BizException("参与成员必须是正常状态的学生");
            }
            ProjectMember m = new ProjectMember();
            m.setProjectId(projectId);
            m.setUserId(uid);
            m.setMemberRole("参与人");
            memberMapper.insert(m);
        }
    }

    /**
     * 覆盖式保存预算。规则集中在 BudgetWriter，申报保存与经费页保存共用同一份实现。
     */
    private void saveBudgets(Integer projectId, List<ProjectForm.BudgetItem> items) {
        BigDecimal total = budgetWriter.replace(projectId, items);
        Project p = projectMapper.selectById(projectId);
        p.setBudgetTotal(total);
        projectMapper.updateById(p);
    }

    /**
     * 编号规则：URP + 立项年度 + 学院代码 + 4 位流水。
     * 流水由 sys_seq 表分配：UPDATE 持有行锁直到事务提交，并发审批在此排队，
     * 不会出现两个事务算出同一编号（原 synchronized 只覆盖计算、不覆盖提交）。
     * 流水超过 9999 时 String.format 自然扩展为 5 位，编号仍唯一且有序。
     */
    private String nextCode(Project p) {
        String deptCode = "GEN";
        if (p.getDeptId() != null) {
            SysDept d = deptMapper.selectById(p.getDeptId());
            if (d != null && StringUtils.hasText(d.getCode())) {
                deptCode = d.getCode();
            }
        }
        String prefix = "URP" + LocalDateTime.now().getYear() + "-" + deptCode + "-";
        // 只操作 sys_seq：原子自增持有行锁直到事务提交，并发审批在此排队
        seqMapper.increase(prefix);
        Integer serial = seqMapper.current(prefix);
        if (serial == null) {
            throw new BizException("项目编号分配失败，请重试");
        }
        return prefix + String.format("%04d", serial);
    }

    private void writeApproval(Project p, String node, SessionUser user, String result, String opinion) {
        ApprovalRecord r = new ApprovalRecord();
        r.setProjectId(p.getId());
        r.setNode(node);
        r.setApproverId(user.getId());
        r.setApproverName(user.getRealName());
        r.setResult(result);
        r.setOpinion(StringUtils.hasText(opinion) ? opinion.trim() : null);
        r.setCreateTime(LocalDateTime.now());
        approvalMapper.insert(r);
    }

    private void enrich(List<Project> list) {
        if (list.isEmpty()) {
            return;
        }
        Set<Integer> userIds = new LinkedHashSet<>();
        Set<Integer> deptIds = new LinkedHashSet<>();
        for (Project p : list) {
            userIds.add(p.getLeaderId());
            if (p.getTeacherId() != null) {
                userIds.add(p.getTeacherId());
            }
            if (p.getDeptId() != null) {
                deptIds.add(p.getDeptId());
            }
        }
        Map<Integer, String> userName = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userName.put(u.getId(), u.getRealName());
            }
        }
        Map<Integer, String> deptName = new HashMap<>();
        if (!deptIds.isEmpty()) {
            for (SysDept d : deptMapper.selectBatchIds(deptIds)) {
                deptName.put(d.getId(), d.getName());
            }
        }
        List<Integer> ids = list.stream().map(Project::getId).collect(Collectors.toList());
        Map<Integer, BigDecimal> used = new HashMap<>();
        if (!ids.isEmpty()) {
            // 只有已通过审批的支出计入"已支出"，待审批金额不影响对外口径
            List<FundExpense> expenses = expenseMapper.selectList(new QueryWrapper<FundExpense>()
                    .in("project_id", ids).eq("status", FundService.APPROVED));
            for (FundExpense e : expenses) {
                used.merge(e.getProjectId(), e.getAmount(), BigDecimal::add);
            }
        }
        Map<Integer, int[]> nodeAgg = new HashMap<>();
        if (!ids.isEmpty()) {
            List<ProjectNode> allNodes = nodeMapper.selectList(new QueryWrapper<ProjectNode>().in("project_id", ids));
            for (ProjectNode n : allNodes) {
                int[] agg = nodeAgg.computeIfAbsent(n.getProjectId(), k -> new int[2]);
                agg[0] += n.getProgress() == null ? 0 : n.getProgress();
                agg[1] += 1;
            }
        }
        for (Project p : list) {
            p.setLeaderName(userName.getOrDefault(p.getLeaderId(), ""));
            p.setTeacherName(p.getTeacherId() == null ? "" : userName.getOrDefault(p.getTeacherId(), ""));
            p.setDeptName(p.getDeptId() == null ? "" : deptName.getOrDefault(p.getDeptId(), ""));
            p.setUsedAmount(used.getOrDefault(p.getId(), BigDecimal.ZERO));
            p.setStatusText(ProjectStatus.textOf(p.getStatus()));
            int[] agg = nodeAgg.get(p.getId());
            p.setProgress(agg == null || agg[1] == 0 ? 0 : (int) Math.round(agg[0] / (double) agg[1]));
        }
    }

    public List<String> projectTypes() {
        List<String> list = new ArrayList<>();
        list.add("基础研究");
        list.add("应用基础研究");
        list.add("技术开发");
        list.add("应用开发");
        return list;
    }

    public List<String> projectLevels() {
        List<String> list = new ArrayList<>();
        list.add("国家级");
        list.add("省级");
        list.add("校级");
        list.add("院级");
        return list;
    }
}
