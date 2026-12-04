package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.FundBudget;
import org.apache.ibatis.annotations.Mapper;

/**
 * 分科目预算表（fund_budget）的访问入口，只继承 BaseMapper。
 *
 * 调用方：BudgetWriter 覆盖式写入并回写总额；FundService 校验科目与额度；
 * ProjectService 在删除项目时清理。
 */
@Mapper
public interface FundBudgetMapper extends BaseMapper<FundBudget> {
}
