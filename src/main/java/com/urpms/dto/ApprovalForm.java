package com.urpms.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审批入参，项目审批与支出审批共用。
 *
 * result 取 PASS 或 REJECT；opinion 在驳回与终止时必填，由 Service 校验，
 * 注解只限制长度。
 */
@Data
public class ApprovalForm {
    /** PASS 通过 / REJECT 驳回 / TERMINATE 终止（终止时可不填） */
    private String result;

    @Size(max = 500, message = "审批意见最多 500 个字符")
    private String opinion;
}
