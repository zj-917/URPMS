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
    public Result<List<FundBudget>> budgets(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(fundService.budgets(id));
    }

    @PutMapping("/budgets")
    public Result<Void> saveBudgets(@PathVariable Integer id, @RequestBody List<ProjectForm.BudgetItem> items) {
        fundService.saveBudgets(id, items, UserContext.get());
        return Result.ok();
    }

    @GetMapping("/expenses")
    public Result<List<FundExpense>> expenses(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(fundService.expenses(id));
    }

    @PostMapping("/expenses")
    public Result<Void> addExpense(@PathVariable Integer id, @Valid @RequestBody ExpenseForm form) {
        form.setProjectId(id);
        fundService.addExpense(form, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/expenses/{expenseId}")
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
    public Result<Map<String, Object>> summary(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(fundService.summary(id));
    }
}
