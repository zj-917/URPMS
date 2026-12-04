package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.FundExpense;
import org.apache.ibatis.annotations.Mapper;

/**
 * 经费支出表（fund_expense）的访问入口，只继承 BaseMapper。
 *
 * 调用方：FundService 负责登记、审批与汇总；ReportService 只读取已通过的支出做统计；
 * ProjectService 在删除项目时清理。
 */
@Mapper
public interface FundExpenseMapper extends BaseMapper<FundExpense> {
}
