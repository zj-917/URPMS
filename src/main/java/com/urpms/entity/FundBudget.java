package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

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
