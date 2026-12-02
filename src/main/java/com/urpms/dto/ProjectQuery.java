package com.urpms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class ProjectQuery {
    @Min(value = 1, message = "页码不能小于 1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 100, message = "每页最多 100 条")
    private Integer pageSize = 10;

    private String keyword;
    private String status;
    private String type;
    private Integer deptId;
    /** mine=我主持的 joined=我参与的 guided=我指导的 todo=待我处理 */
    private String scope;
}
