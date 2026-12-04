package com.urpms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 项目列表的查询条件。
 *
 * keyword 同时匹配项目名称与编号；scope 决定行级过滤（mine 我主持 / joined 我参与 /
 * guided 我指导 / todo 待我处理），为空时按角色返回默认可见范围。
 * 分页参数先在这里做一次上下限收敛，Service 里还会再兜底一次。
 */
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
