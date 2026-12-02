package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.urpms.common.BizException;
import com.urpms.common.Validate;
import com.urpms.dto.ProjectForm;
import com.urpms.entity.FundBudget;
import com.urpms.mapper.FundBudgetMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 预算写入的唯一入口。
 * 申报保存（ProjectService）与经费页单独保存（FundService）原先各写了一份
 * "删除重插 + 科目去重 + 金额校验"，规则容易漂移，现集中于此。
 */
@Component
public class BudgetWriter {

    private final FundBudgetMapper budgetMapper;

    public BudgetWriter(FundBudgetMapper budgetMapper) {
        this.budgetMapper = budgetMapper;
    }

    /**
     * 覆盖式保存预算：先清空再写入，同一科目只允许一行。
     *
     * @return 预算合计，调用方负责同步 project.budget_total
     */
    public BigDecimal replace(Integer projectId, List<ProjectForm.BudgetItem> items) {
        budgetMapper.delete(new QueryWrapper<FundBudget>().eq("project_id", projectId));
        BigDecimal total = BigDecimal.ZERO;
        if (items == null || items.isEmpty()) {
            return total;
        }
        Set<String> subjects = new HashSet<>();
        for (ProjectForm.BudgetItem it : items) {
            String subject = Validate.trimToNull(it.getSubject());
            if (subject == null) {
                throw new BizException("预算科目不能为空");
            }
            Validate.maxLen(subject, 30, "预算科目");
            if (!subjects.add(subject)) {
                throw new BizException("预算科目「" + subject + "」重复，请合并后再保存");
            }
            Validate.money(it.getAmount(), "预算金额", true);
            FundBudget b = new FundBudget();
            b.setProjectId(projectId);
            b.setSubject(subject);
            b.setAmount(it.getAmount());
            budgetMapper.insert(b);
            total = total.add(it.getAmount());
        }
        return total;
    }
}
