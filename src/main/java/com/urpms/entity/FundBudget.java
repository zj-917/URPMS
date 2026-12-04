package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 分科目预算，对应 fund_budget。同一项目、同一科目只允许一行。
 *
 * usedAmount / pendingAmount 不落库：由 FundService 按支出状态汇总后回填，
 * 分别是已通过金额与待审批金额，两者之和即该科目已占用的额度。
 */
@Data
@TableName("fund_budget")
public class FundBudget {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer projectId;
    private String subject;
    private BigDecimal amount;

    @TableField(exist = false)
    private BigDecimal usedAmount;

    /** 待审批金额：已登记但尚未通过审批，占用额度但不计入已支出 */
    @TableField(exist = false)
    private BigDecimal pendingAmount;
}
