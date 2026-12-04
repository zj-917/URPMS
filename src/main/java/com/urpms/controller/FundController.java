package com.urpms.controller;

import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.dto.ApprovalForm;
import com.urpms.dto.ExpenseForm;
import com.urpms.dto.ProjectForm;
import com.urpms.entity.FundBudget;
import com.urpms.entity.FundExpense;
import com.urpms.service.FundService;
import com.urpms.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 项目经费入口，路径挂在 /projects/{id} 之下，天然复用项目的可见性校验。
 *
 * 覆盖预算读写、支出登记与删除、支出审批、经费汇总五类操作。
 */
@RestController
@RequestMapping("/api/projects/{id}")
public class FundController {

    private final FundService fundService;
    private final ProjectService projectService;

    public FundController(FundService fundService, ProjectService projectService) {
        this.fundService = fundService;
        this.projectService = projectService;
    }

    @GetMapping("/budgets")
/** 分科目预算，按科目合并后返回，并带已用与待审金额。 */
    public Result<List<FundBudget>> budgets(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(fundService.budgets(id));
    }

    @PutMapping("/budgets")
/** 覆盖式保存预算，仅负责人或管理员，且项目必须在执行中。 */
    public Result<Void> saveBudgets(@PathVariable Integer id, @RequestBody List<ProjectForm.BudgetItem> items) {
        fundService.saveBudgets(id, items, UserContext.get());
        return Result.ok();
    }

    @GetMapping("/expenses")
/** 支出明细，按支出日期倒序。 */
    public Result<List<FundExpense>> expenses(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(fundService.expenses(id));
    }

    @PostMapping("/expenses")
/** 登记支出，落库为待审批状态，不直接计入已支出。 */
    public Result<Void> addExpense(@PathVariable Integer id, @Valid @RequestBody ExpenseForm form) {
        form.setProjectId(id);
        fundService.addExpense(form, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/expenses/{expenseId}")
/** 删除支出：待审与已驳回可删，已通过仅管理员可冲正。 */
    public Result<Void> deleteExpense(@PathVariable Integer id, @PathVariable Integer expenseId) {
        fundService.removeExpense(id, expenseId, UserContext.get());
        return Result.ok();
    }

    /** 支出审批：指导教师或科研处管理员。 */
    @PostMapping("/expenses/{expenseId}/audit")
    public Result<Void> auditExpense(@PathVariable Integer id, @PathVariable Integer expenseId,
                                     @Valid @RequestBody ApprovalForm form) {
        fundService.auditExpense(id, expenseId, form.getResult(), form.getOpinion(), UserContext.get());
        return Result.ok();
    }

    @GetMapping("/fund-summary")
/** 经费汇总：预算、已支出、待审、可用余额与执行率。 */
    public Result<Map<String, Object>> summary(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(fundService.summary(id));
    }
}
