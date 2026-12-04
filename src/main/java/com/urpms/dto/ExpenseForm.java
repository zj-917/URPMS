package com.urpms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 支出登记入参。
 *
 * projectId 由控制器用路径参数覆盖，前端传值无效；
 * 金额的正数与小数位由注解拦截，业务侧再校验科目必须在预算内、累计占用不超额度。
 */
@Data
public class ExpenseForm {
    private Integer projectId;

    @NotBlank(message = "请选择预算科目")
    @Size(max = 30, message = "预算科目最多 30 个字符")
    private String subject;

    @NotNull(message = "支出金额不能为空")
    @DecimalMin(value = "0.01", message = "支出金额必须大于 0")
    @Digits(integer = 10, fraction = 2, message = "支出金额最多保留两位小数")
    private BigDecimal amount;

    private LocalDate expenseDate;

    @Size(max = 255, message = "支出事由最多 255 个字符")
    private String reason;
}
