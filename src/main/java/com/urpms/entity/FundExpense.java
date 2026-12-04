package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 经费支出，对应 fund_expense，带审批状态。
 *
 * status 三态：PENDING（登记后的默认值）→ APPROVED 或 REJECTED。
 * 只有 APPROVED 计入「已支出」，PENDING 仍占用科目额度，避免多笔待审叠加突破预算。
 * operatorId 是登记人，auditor* 是审批人与审批信息。
 */
@Data
@TableName("fund_expense")
public class FundExpense {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer projectId;
    private String subject;
    private BigDecimal amount;
    private LocalDate expenseDate;
    private String reason;
    /** PENDING 待审批 / APPROVED 已通过 / REJECTED 已驳回 */
    private String status;
    private Integer auditorId;
    private String auditorName;
    private LocalDateTime auditTime;
    private String auditOpinion;
    private Integer operatorId;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String operatorName;

    /** 待审列表展示用，不落库 */
    @TableField(exist = false)
    private String projectName;
}
