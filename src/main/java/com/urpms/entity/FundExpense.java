package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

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
