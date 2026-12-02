package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.urpms.auth.SessionUser;
import com.urpms.entity.Achievement;
import com.urpms.entity.FundExpense;
import com.urpms.entity.Project;
import com.urpms.entity.SysDept;
import com.urpms.enums.ProjectStatus;
import com.urpms.mapper.AchievementMapper;
import com.urpms.mapper.FundExpenseMapper;
import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.SysDeptMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 统计报表服务。数据口径与项目列表一致（受数据权限约束），
 * 聚合在内存中完成，便于维护同一套代码。
 */
@Service
public class ReportService {

    private final ProjectService projectService;
    private final ProjectMapper projectMapper;
    private final FundExpenseMapper expenseMapper;
    private final AchievementMapper achievementMapper;
    private final SysDeptMapper deptMapper;

    public ReportService(ProjectService projectService, ProjectMapper projectMapper,
                         FundExpenseMapper expenseMapper, AchievementMapper achievementMapper,
                         SysDeptMapper deptMapper) {
        this.projectService = projectService;
        this.projectMapper = projectMapper;
        this.expenseMapper = expenseMapper;
        this.achievementMapper = achievementMapper;
        this.deptMapper = deptMapper;
    }

    private List<Project> visibleProjects(SessionUser user) {
        List<Integer> ids = projectService.visibleProjectIds(user);
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        return projectMapper.selectBatchIds(ids);
    }

    /** 已立项（含执行中、待结题、已结题、已终止）的预算才计入“批复预算”。 */
    private boolean approved(Project p) {
        String s = p.getStatus();
        return ProjectStatus.RUNNING.name().equals(s)
                || ProjectStatus.PENDING_FINISH.name().equals(s)
                || ProjectStatus.FINISHED.name().equals(s)
                || ProjectStatus.TERMINATED.name().equals(s);
    }

    /** 顶部指标卡：项目总数、在研、待办、已结题、经费总额、已支出、成果数。 */
    public Map<String, Object> overview(SessionUser user) {
        List<Project> projects = visibleProjects(user);
        Map<String, Object> m = new LinkedHashMap<>();
        long running = 0, pending = 0, finished = 0, draft = 0;
        BigDecimal budget = BigDecimal.ZERO;
        for (Project p : projects) {
            String s = p.getStatus();
            if (ProjectStatus.RUNNING.name().equals(s)) {
                running++;
            } else if (ProjectStatus.PENDING_TEACHER.name().equals(s)
                    || ProjectStatus.PENDING_ADMIN.name().equals(s)
                    || ProjectStatus.PENDING_FINISH.name().equals(s)) {
                pending++;
            } else if (ProjectStatus.FINISHED.name().equals(s)) {
                finished++;
            } else if (ProjectStatus.DRAFT.name().equals(s) || ProjectStatus.REJECTED.name().equals(s)) {
                draft++;
            }
            if (approved(p) && p.getBudgetTotal() != null) {
                budget = budget.add(p.getBudgetTotal());
            }
        }
        List<Project> fundProjects = projects.stream().filter(this::approved).toList();
        BigDecimal used = totalExpense(fundProjects);
        long achievements = countAchievements(user);

        m.put("projectTotal", projects.size());
        m.put("runningCount", running);
        m.put("pendingCount", pending);
        m.put("finishedCount", finished);
        m.put("draftCount", draft);
        m.put("budgetTotal", budget);
        m.put("usedTotal", used);
        m.put("budgetRate", rate(used, budget));
        m.put("achievementCount", achievements);
        m.put("todoCount", projectService.todoCount(user));
        m.put("pendingExpenseCount", countPendingExpenses(user));
        return m;
    }

    /** 待我审批的支出笔数，与学生无关，仅教师和管理员有值。 */
    private long countPendingExpenses(SessionUser user) {
        if (!user.isAdmin() && !user.isTeacher()) {
            return 0;
        }
        QueryWrapper<Project> pw = new QueryWrapper<Project>().select("id")
                .eq("status", ProjectStatus.RUNNING.name());
        if (user.isTeacher()) {
            pw.eq("teacher_id", user.getId());
        }
        List<Integer> ids = projectMapper.selectList(pw).stream().map(Project::getId).toList();
        if (ids.isEmpty()) {
            return 0;
        }
        return expenseMapper.selectCount(new QueryWrapper<FundExpense>()
                .in("project_id", ids).eq("status", FundService.PENDING));
    }

    private long countAchievements(SessionUser user) {
        if (user.isAdmin()) {
            return achievementMapper.selectCount(null);
        }
        List<Integer> ids = projectService.visibleProjectIds(user);
        QueryWrapper<Achievement> w = new QueryWrapper<>();
        if (ids.isEmpty()) {
            w.eq("owner_id", user.getId());
        } else {
            w.and(x -> x.in("project_id", ids).or().eq("owner_id", user.getId()));
        }
        return achievementMapper.selectCount(w);
    }

    private BigDecimal totalExpense(List<Project> projects) {
        if (projects.isEmpty()) {
            return BigDecimal.ZERO;
        }
        List<Integer> ids = projects.stream().map(Project::getId).toList();
        BigDecimal sum = BigDecimal.ZERO;
        for (FundExpense e : expenseMapper.selectList(new QueryWrapper<FundExpense>()
                    .in("project_id", ids).eq("status", FundService.APPROVED))) {
            sum = sum.add(e.getAmount());
        }
        return sum;
    }

    /** 报表页所需全部图表数据。 */
    public Map<String, Object> charts(SessionUser user) {
        List<Project> projects = visibleProjects(user);
        List<Project> fundProjects = projects.stream().filter(this::approved).toList();
        Map<String, Object> m = new LinkedHashMap<>();

        m.put("typeDist", groupCount(projects, Project::getType));
        m.put("levelDist", groupCount(projects, Project::getLevel));
        m.put("statusDist", groupCountText(projects));

        Map<Integer, String> depts = new HashMap<>();
        for (SysDept d : deptMapper.selectList(null)) {
            depts.put(d.getId(), d.getName());
        }
        Map<String, Long> byDept = new LinkedHashMap<>();
        for (Project p : projects) {
            String name = p.getDeptId() == null ? "未指定" : depts.getOrDefault(p.getDeptId(), "未指定");
            byDept.merge(name, 1L, Long::sum);
        }
        m.put("deptDist", toPairs(byDept));

        // 经费执行明细只展示已立项项目，避免把草稿/已驳回项目的申报预算当作执行预算
        Map<Integer, BigDecimal> usedMap = new HashMap<>();
        if (!fundProjects.isEmpty()) {
            List<Integer> ids = fundProjects.stream().map(Project::getId).toList();
            for (FundExpense e : expenseMapper.selectList(new QueryWrapper<FundExpense>()
                    .in("project_id", ids).eq("status", FundService.APPROVED))) {
                usedMap.merge(e.getProjectId(), e.getAmount(), BigDecimal::add);
            }
        }
        List<Map<String, Object>> fundRows = new ArrayList<>();
        for (Project p : fundProjects) {
            BigDecimal used = usedMap.getOrDefault(p.getId(), BigDecimal.ZERO);
            BigDecimal budget = p.getBudgetTotal() == null ? BigDecimal.ZERO : p.getBudgetTotal();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("projectId", p.getId());
            row.put("name", p.getName());
            row.put("dept", p.getDeptId() == null ? "" : depts.getOrDefault(p.getDeptId(), ""));
            row.put("status", p.getStatus());
            row.put("statusText", ProjectStatus.textOf(p.getStatus()));
            row.put("budget", budget);
            row.put("used", used);
            row.put("remain", budget.subtract(used));
            row.put("rate", rate(used, budget));
            fundRows.add(row);
        }
        fundRows.sort(Comparator.comparing(o -> ((BigDecimal) o.get("used")).negate()));
        m.put("fundRows", fundRows);

        // 近 12 个月支出趋势
        Map<String, BigDecimal> monthly = new TreeMap<>();
        YearMonth now = YearMonth.now();
        for (int i = 11; i >= 0; i--) {
            monthly.put(now.minusMonths(i).toString(), BigDecimal.ZERO);
        }
        if (!fundProjects.isEmpty()) {
            List<Integer> ids = fundProjects.stream().map(Project::getId).toList();
            for (FundExpense e : expenseMapper.selectList(new QueryWrapper<FundExpense>()
                    .in("project_id", ids).eq("status", FundService.APPROVED))) {
                if (e.getExpenseDate() == null) {
                    continue;
                }
                String key = YearMonth.from(e.getExpenseDate()).toString();
                if (monthly.containsKey(key)) {
                    monthly.merge(key, e.getAmount(), BigDecimal::add);
                }
            }
        }
        List<String> months = new ArrayList<>();
        List<BigDecimal> monthValues = new ArrayList<>();
        monthly.forEach((k, v) -> {
            months.add(k);
            monthValues.add(v);
        });
        m.put("monthLabels", months);
        m.put("monthValues", monthValues);

        // 经费科目结构
        Map<String, BigDecimal> bySubject = new LinkedHashMap<>();
        if (!fundProjects.isEmpty()) {
            List<Integer> ids = fundProjects.stream().map(Project::getId).toList();
            for (FundExpense e : expenseMapper.selectList(new QueryWrapper<FundExpense>()
                    .in("project_id", ids).eq("status", FundService.APPROVED))) {
                bySubject.merge(e.getSubject(), e.getAmount(), BigDecimal::add);
            }
        }
        List<Map<String, Object>> subjectRows = new ArrayList<>();
        bySubject.forEach((k, v) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", k);
            row.put("value", v);
            subjectRows.add(row);
        });
        m.put("subjectDist", subjectRows);
        return m;
    }

    private List<Map<String, Object>> groupCount(List<Project> list, java.util.function.Function<Project, String> f) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (Project p : list) {
            String k = f.apply(p);
            map.merge(k == null ? "未填写" : k, 1L, Long::sum);
        }
        return toPairs(map);
    }

    private List<Map<String, Object>> groupCountText(List<Project> list) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (ProjectStatus s : ProjectStatus.values()) {
            long c = list.stream().filter(p -> s.name().equals(p.getStatus())).count();
            if (c > 0) {
                map.put(s.getText(), c);
            }
        }
        return toPairs(map);
    }

    private List<Map<String, Object>> toPairs(Map<String, Long> map) {
        List<Map<String, Object>> rows = new ArrayList<>();
        map.forEach((k, v) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", k);
            row.put("value", v);
            rows.add(row);
        });
        return rows;
    }

    private int rate(BigDecimal used, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        return used.multiply(BigDecimal.valueOf(100)).divide(total, 0, RoundingMode.HALF_UP).intValue();
    }
}
