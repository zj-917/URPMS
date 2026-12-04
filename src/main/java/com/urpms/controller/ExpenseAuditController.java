package com.urpms.controller;

import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.entity.FundExpense;
import com.urpms.service.FundService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 待我审批的支出（教师看本人指导项目，管理员看全部）。 */
@RestController
@RequestMapping("/api/expenses")
public class ExpenseAuditController {

    private final FundService fundService;

    public ExpenseAuditController(FundService fundService) {
        this.fundService = fundService;
    }

    @GetMapping("/pending")
/** 待我审批的支出：教师看自己指导的项目，管理员看全部。 */
    public Result<List<FundExpense>> pending() {
        return Result.ok(fundService.pendingAudits(UserContext.get()));
    }
}
