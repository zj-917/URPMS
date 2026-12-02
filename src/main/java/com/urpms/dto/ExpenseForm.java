package com.urpms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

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
