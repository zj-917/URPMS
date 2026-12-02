package com.urpms.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ApprovalForm {
    /** PASS 通过 / REJECT 驳回 / TERMINATE 终止（终止时可不填） */
    private String result;

    @Size(max = 500, message = "审批意见最多 500 个字符")
    private String opinion;
}
