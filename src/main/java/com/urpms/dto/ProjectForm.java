package com.urpms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 项目申报与修改的入参。
 *
 * 只承载用户填写的内容：负责人取自会话，学院强制取学籍所在学院，编号与状态由 Service 决定，
 * 因此都不在此处接收。budgets 交给 BudgetWriter 覆盖式写入，memberIds 由 Service 去重并校验学生身份。
 */
@Data
public class ProjectForm {
    private Integer id;

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 120, message = "项目名称最多 120 个字符")
    private String name;

    @NotBlank(message = "请选择项目类型")
    @Size(max = 30, message = "项目类型最多 30 个字符")
    private String type;

    @Size(max = 30, message = "项目级别最多 30 个字符")
    private String level;

    private Integer teacherId;
    private Integer deptId;
    private LocalDate startDate;
    private LocalDate endDate;

    @Size(max = 2000, message = "研究内容最多 2000 个字符")
    private String summary;

    @Size(max = 1000, message = "预期成果最多 1000 个字符")
    private String expected;

    private List<Integer> memberIds;

    @Valid
    private List<BudgetItem> budgets;

    @Data
    public static class BudgetItem {
        @NotBlank(message = "预算科目不能为空")
        @Size(max = 30, message = "预算科目最多 30 个字符")
        private String subject;

        @DecimalMin(value = "0.00", message = "预算金额不能为负数")
        @Digits(integer = 10, fraction = 2, message = "预算金额最多保留两位小数")
        private BigDecimal amount;
    }
}
