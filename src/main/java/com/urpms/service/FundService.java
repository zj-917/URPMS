package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.urpms.auth.SessionUser;
import com.urpms.common.BizException;
import com.urpms.common.Validate;
import com.urpms.dto.ExpenseForm;
import com.urpms.dto.ProjectForm;
import com.urpms.entity.FundBudget;
import com.urpms.entity.FundExpense;
import com.urpms.entity.Project;
import com.urpms.entity.SysUser;
import com.urpms.enums.ProjectStatus;
import com.urpms.mapper.FundBudgetMapper;
import com.urpms.mapper.FundExpenseMapper;
import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 经费业务：预算编制、支出登记、审批、额度校验。
 *
 * 支出状态：PENDING 待审批 → APPROVED 已通过 / REJECTED 已驳回。
 * 额度占用 = 已通过 + 待审批，避免多笔待审支出叠加后突破科目预算；
 * 对外展示的"已支出"只统计已通过，保证报表口径与审批结果一致。
 */
@Service
public class FundService {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private final FundBudgetMapper budgetMapper;
    private final FundExpenseMapper expenseMapper;
    private final ProjectMapper projectMapper;
    private final SysUserMapper userMapper;
    private final BudgetWriter budgetWriter;
    private final SystemService systemService;

    public FundService(FundBudgetMapper budgetMapper, FundExpenseMapper expenseMapper,
                       ProjectMapper projectMapper, SysUserMapper userMapper,
                       BudgetWriter budgetWriter, SystemService systemService) {
        this.budgetMapper = budgetMapper;
        this.expenseMapper = expenseMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.budgetWriter = budgetWriter;
        this.systemService = systemService;
    }

    /**
     * 取项目并校验存在性，供本类内部复用。
     *
     * 只判断"有没有"，不判断"能不能看"——调用方必须自己补 checkOwner 或走 ProjectService.detail。
     */
    public Project projectOf(Integer projectId) {
        Project p = projectMapper.selectById(projectId);
        if (p == null) {
            throw new BizException("项目不存在");
        }
        return p;
    }

    /**
     * 按科目汇总预算。即使历史数据中同一科目存在多行，也合并为一行，
     * 避免额度校验与报表重复计数。
     */
    public List<FundBudget> budgets(Integer projectId) {
        List<FundBudget> rows = budgetMapper.selectList(new QueryWrapper<FundBudget>()
                .eq("project_id", projectId).orderByAsc("id"));
        Map<String, FundBudget> merged = new LinkedHashMap<>();
        for (FundBudget b : rows) {
            FundBudget one = merged.get(b.getSubject());
            if (one == null) {
                one = new FundBudget();
                one.setId(b.getId());
                one.setProjectId(b.getProjectId());
                one.setSubject(b.getSubject());
                one.setAmount(BigDecimal.ZERO);
                merged.put(b.getSubject(), one);
            }
            one.setAmount(one.getAmount().add(b.getAmount()));
        }
        List<FundBudget> list = new ArrayList<>(merged.values());
        Map<String, BigDecimal> used = sumBySubject(projectId, APPROVED);
        Map<String, BigDecimal> pending = sumBySubject(projectId, PENDING);
        for (FundBudget b : list) {
            b.setUsedAmount(used.getOrDefault(b.getSubject(), BigDecimal.ZERO));
            b.setPendingAmount(pending.getOrDefault(b.getSubject(), BigDecimal.ZERO));
        }
        return list;
    }

    /** 按状态汇总各科目金额。 */
    private Map<String, BigDecimal> sumBySubject(Integer projectId, String status) {
        Map<String, BigDecimal> sum = new HashMap<>();
        QueryWrapper<FundExpense> w = new QueryWrapper<FundExpense>().eq("project_id", projectId);
        if (status != null) {
            w.eq("status", status);
        }
        for (FundExpense e : expenseMapper.selectList(w)) {
            sum.merge(e.getSubject(), e.getAmount(), BigDecimal::add);
        }
        return sum;
    }

    /**
     * 加锁统计某科目已占用额度（已通过 + 待审批）。
     * 必须用锁定读（FOR UPDATE）而不是普通查询：事务在 projectOf 时已建立快照，
     * 普通 SELECT 读不到并发事务刚提交的支出，会导致两笔待审同时通过额度校验。
     */
    private BigDecimal committedWithLock(Integer projectId, String subject) {
        return expenseMapper.selectList(new QueryWrapper<FundExpense>()
                        .eq("project_id", projectId).eq("subject", subject)
                        .in("status", APPROVED, PENDING)
                        .last("FOR UPDATE"))
                .stream().map(FundExpense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    /**
     * 保存预算（经费页入口）：仅负责人或管理员可改，项目必须在执行中。
     * 实际写入委托 BudgetWriter，与申报页共用同一套校验与总额回写逻辑。
     */
    public void saveBudgets(Integer projectId, List<ProjectForm.BudgetItem> items, SessionUser user) {
        Project p = projectOf(projectId);
        checkOwner(p, user);
        if (!ProjectStatus.DRAFT.name().equals(p.getStatus())
                && !ProjectStatus.REJECTED.name().equals(p.getStatus())) {
            throw new BizException("项目已提交审批，预算不可直接修改；如需调整请走变更流程");
        }
        BigDecimal total = budgetWriter.replace(projectId, items);
        p.setBudgetTotal(total);
        p.setUpdateTime(LocalDateTime.now());
        projectMapper.updateById(p);
        systemService.log(user, "保存预算", "项目 #" + projectId + " 预算合计 " + total);
    }

    /** 项目支出明细，按支出日期倒序（同日按主键倒序），并补齐登记人姓名。 */
    public List<FundExpense> expenses(Integer projectId) {
        List<FundExpense> list = expenseMapper.selectList(new QueryWrapper<FundExpense>()
                .eq("project_id", projectId).orderByDesc("expense_date").orderByDesc("id"));
        Map<Integer, String> names = new HashMap<>();
        for (FundExpense e : list) {
            if (e.getOperatorId() != null) {
                String n = names.computeIfAbsent(e.getOperatorId(), id -> {
                    SysUser u = userMapper.selectById(id);
                    return u == null ? "" : u.getRealName();
                });
                e.setOperatorName(n);
            }
        }
        return list;
    }

    @Transactional
    /**
     * 登记支出：写入一条待审批记录，不直接计入已支出。
     *
     * 校验链：项目存在且执行中 → 操作人是负责人或管理员 → 科目必须在预算内 →
     * 日期落在项目周期内且不晚于今天 → 已通过 + 待审金额不超该科目额度（锁定读）。
     */
    public void addExpense(ExpenseForm f, SessionUser user) {
        Project p = projectOf(f.getProjectId());
        checkOwner(p, user);
        if (!ProjectStatus.RUNNING.name().equals(p.getStatus())) {
            throw new BizException("只有执行中的项目可以登记支出");
        }
        String subject = Validate.trimToNull(f.getSubject());
        if (subject == null) {
            throw new BizException("请选择预算科目");
        }
        Validate.maxLen(subject, 30, "预算科目");
        Validate.money(f.getAmount(), "支出金额", false);
        Validate.maxLen(f.getReason(), 255, "支出事由");

        LocalDate expenseDate = f.getExpenseDate() == null ? LocalDate.now() : f.getExpenseDate();
        if (expenseDate.isAfter(LocalDate.now())) {
            throw new BizException("支出日期不能晚于今天");
        }
        if (p.getStartDate() != null && expenseDate.isBefore(p.getStartDate())) {
            throw new BizException("支出日期不能早于项目开始日期");
        }

        // 对预算行加行锁，避免并发登记时两笔支出同时通过额度校验
        List<FundBudget> budgets = budgetMapper.selectList(new QueryWrapper<FundBudget>()
                .eq("project_id", p.getId()).eq("subject", subject).last("FOR UPDATE"));
        if (budgets.isEmpty()) {
            throw new BizException("科目「" + subject + "」不在预算范围内，请先调整预算");
        }
        BigDecimal limit = budgets.stream().map(FundBudget::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // 额度占用含待审批：已通过 + 待审，防止多笔待审叠加突破预算
        BigDecimal committed = committedWithLock(p.getId(), subject);
        BigDecimal after = committed.add(f.getAmount());
        if (after.compareTo(limit) > 0) {
            throw new BizException(String.format(
                    "科目「%s」预算 %.2f 元，已支出（含待审批）%.2f 元，剩余 %.2f 元，本次支出 %.2f 元将超支",
                    subject, limit, committed, limit.subtract(committed), f.getAmount()));
        }

        FundExpense e = new FundExpense();
        e.setProjectId(p.getId());
        e.setSubject(subject);
        e.setAmount(f.getAmount());
        e.setExpenseDate(expenseDate);
        e.setReason(Validate.trimToNull(f.getReason()));
        e.setStatus(PENDING);
        e.setOperatorId(user.getId());
        e.setCreateTime(LocalDateTime.now());
        expenseMapper.insert(e);
        systemService.log(user, "登记支出",
                "项目 #" + p.getId() + " " + subject + " " + f.getAmount() + " 元（待审批）");
    }

    /**
     * 支出审批。只有该项目的指导教师或科研处管理员可以审批；
     * 通过时再次校验额度，防止审批期间预算被其他支出占满。
     */
    @Transactional
    public void auditExpense(Integer projectId, Integer expenseId, String result, String opinion, SessionUser user) {
        if (!"PASS".equals(result) && !"REJECT".equals(result)) {
            throw new BizException("审批结果不合法，只能是 PASS 或 REJECT");
        }
        Validate.maxLen(opinion, 500, "审批意见");
        boolean pass = "PASS".equals(result);
        if (!pass && !StringUtils.hasText(opinion)) {
            throw new BizException("驳回必须填写审批意见");
        }

        FundExpense e = expenseMapper.selectById(expenseId);
        if (e == null) {
            throw new BizException("支出记录不存在");
        }
        if (!e.getProjectId().equals(projectId)) {
            throw new BizException("支出记录不属于该项目");
        }
        Project p = projectOf(e.getProjectId());
        if (!user.isAdmin() && !(user.isTeacher() && user.getId().equals(p.getTeacherId()))) {
            throw new BizException(403, "只有指导教师或科研处管理员可以审批支出");
        }
        if (!PENDING.equals(e.getStatus())) {
            throw new BizException("该笔支出已处理，不能重复审批");
        }
        if (!ProjectStatus.RUNNING.name().equals(p.getStatus())) {
            throw new BizException("只有执行中的项目可以审批支出");
        }

        if (pass) {
            List<FundBudget> budgets = budgetMapper.selectList(new QueryWrapper<FundBudget>()
                    .eq("project_id", p.getId()).eq("subject", e.getSubject()).last("FOR UPDATE"));
            BigDecimal limit = budgets.stream().map(FundBudget::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // 锁定读后再扣掉本笔，确保并发审批不会同时通过
            BigDecimal committed = committedWithLock(p.getId(), e.getSubject()).subtract(e.getAmount());
            if (committed.add(e.getAmount()).compareTo(limit) > 0) {
                throw new BizException("该科目可用额度不足，无法通过审批");
            }
            e.setStatus(APPROVED);
        } else {
            e.setStatus(REJECTED);
        }
        // 条件更新：只有仍处于待审批时才落审批结果，避免并发重复审批互相覆盖
        int rows = expenseMapper.update(null, new UpdateWrapper<FundExpense>()
                .eq("id", expenseId).eq("status", PENDING)
                .set("status", pass ? APPROVED : REJECTED)
                .set("auditor_id", user.getId())
                .set("auditor_name", user.getRealName())
                .set("audit_time", LocalDateTime.now())
                .set("audit_opinion", StringUtils.hasText(opinion) ? opinion.trim() : null));
        if (rows == 0) {
            throw new BizException("该笔支出已处理，不能重复审批");
        }
        systemService.log(user, pass ? "支出审批通过" : "支出审批驳回",
                "项目 #" + p.getId() + " " + e.getSubject() + " " + e.getAmount() + " 元");
    }

    /**
     * 待我审批的支出：教师看本人指导项目，管理员看全部。
     * 供「待办审批」页统一列出，避免教师必须逐个进入项目详情才能发现待审支出。
     */
    public List<FundExpense> pendingAudits(SessionUser user) {
        if (!user.isAdmin() && !user.isTeacher()) {
            throw new BizException(403, "只有教师或管理员可以查看待审批支出");
        }
        QueryWrapper<Project> pw = new QueryWrapper<Project>().select("id", "name")
                .eq("status", ProjectStatus.RUNNING.name());
        if (user.isTeacher()) {
            pw.eq("teacher_id", user.getId());
        }
        List<Project> projects = projectMapper.selectList(pw);
        if (projects.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Integer, String> projectNames = new HashMap<>();
        for (Project p : projects) {
            projectNames.put(p.getId(), p.getName());
        }
        List<FundExpense> list = expenseMapper.selectList(new QueryWrapper<FundExpense>()
                .in("project_id", projectNames.keySet())
                .eq("status", PENDING)
                .orderByAsc("expense_date").orderByDesc("id")
                .last("limit 100"));
        Map<Integer, String> names = new HashMap<>();
        for (FundExpense e : list) {
            e.setProjectName(projectNames.get(e.getProjectId()));
            if (e.getOperatorId() != null) {
                String n = names.computeIfAbsent(e.getOperatorId(), uid -> {
                    SysUser u = userMapper.selectById(uid);
                    return u == null ? "" : u.getRealName();
                });
                e.setOperatorName(n);
            }
        }
        return list;
    }

    @Transactional
    /**
     * 删除支出：待审与已驳回可删，已通过只有管理员能删（冲正）。
     *
     * 同时校验支出确实属于路径中的项目，避免传错 id 误删他人记录。
     */
    public void removeExpense(Integer projectId, Integer expenseId, SessionUser user) {
        FundExpense e = expenseMapper.selectById(expenseId);
        if (e == null) {
            throw new BizException("支出记录不存在");
        }
        if (!e.getProjectId().equals(projectId)) {
            throw new BizException("支出记录不属于该项目");
        }
        Project p = projectOf(e.getProjectId());
        checkOwner(p, user);
        // 已通过的支出只能由科研处冲正；待审/已驳回可随时删除（不涉及账目）
        if (APPROVED.equals(e.getStatus()) && !user.isAdmin()) {
            throw new BizException("已通过审批的支出不可删除，如需冲正请联系科研处");
        }
        if (expenseMapper.deleteById(expenseId) == 0) {
            throw new BizException("支出记录已被删除，请刷新后重试");
        }
        systemService.log(user, "删除支出", "项目 #" + p.getId() + " " + e.getSubject() + " " + e.getAmount() + " 元");
    }

    /** 待审批支出笔数，供结题前置校验使用。 */
    public long pendingCount(Integer projectId) {
        return expenseMapper.selectCount(new QueryWrapper<FundExpense>()
                .eq("project_id", projectId).eq("status", PENDING));
    }

    /**
     * 项目终止时清理待审支出，避免留下既不能审批也不能删除的僵尸记录。
     * 已通过的历史支出保持不变，仍计入执行数据。
     */
    @Transactional
    public void closePendingExpenses(Integer projectId, SessionUser operator, String reason) {
        List<FundExpense> pending = expenseMapper.selectList(new QueryWrapper<FundExpense>()
                .eq("project_id", projectId).eq("status", PENDING));
        for (FundExpense e : pending) {
            e.setStatus(REJECTED);
            e.setAuditorId(operator.getId());
            e.setAuditorName(operator.getRealName());
            e.setAuditTime(LocalDateTime.now());
            e.setAuditOpinion(reason);
            expenseMapper.updateById(e);
        }
        if (!pending.isEmpty()) {
            systemService.log(operator, "项目终止清理待审支出",
                    "项目 #" + projectId + " 共 " + pending.size() + " 笔待审支出已驳回");
        }
    }

    /** 经费概览：总额、已支出、待审批、可用余额、分科目明细。 */
    public Map<String, Object> summary(Integer projectId) {
        Project p = projectOf(projectId);
        List<FundBudget> budgets = budgets(projectId);
        BigDecimal totalBudget = BigDecimal.ZERO;
        BigDecimal totalUsed = BigDecimal.ZERO;
        BigDecimal totalPending = BigDecimal.ZERO;
        List<Map<String, Object>> rows = new ArrayList<>();
        for (FundBudget b : budgets) {
            BigDecimal used = b.getUsedAmount() == null ? BigDecimal.ZERO : b.getUsedAmount();
            BigDecimal pending = b.getPendingAmount() == null ? BigDecimal.ZERO : b.getPendingAmount();
            totalBudget = totalBudget.add(b.getAmount());
            totalUsed = totalUsed.add(used);
            totalPending = totalPending.add(pending);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("subject", b.getSubject());
            row.put("amount", b.getAmount());
            row.put("used", used);
            row.put("pending", pending);
            row.put("remain", b.getAmount().subtract(used).subtract(pending));
            row.put("rate", rate(used, b.getAmount()));
            rows.add(row);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("projectId", p.getId());
        m.put("budgetTotal", totalBudget);
        m.put("usedTotal", totalUsed);
        m.put("pendingTotal", totalPending);
        m.put("remainTotal", totalBudget.subtract(totalUsed).subtract(totalPending));
        m.put("rate", rate(totalUsed, totalBudget));
        m.put("subjects", rows);
        return m;
    }

    private int rate(BigDecimal used, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        return used.multiply(BigDecimal.valueOf(100)).divide(total, 0, RoundingMode.HALF_UP).intValue();
    }

    private void checkOwner(Project p, SessionUser user) {
        if (!user.isAdmin() && !user.getId().equals(p.getLeaderId())) {
            throw new BizException(403, "只有项目负责人或管理员可以操作经费");
        }
    }
}
