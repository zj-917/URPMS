package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 科研项目主表实体，对应 project。
 *
 * status 存 ProjectStatus 的枚举名；code 在立项通过时生成，受唯一索引保护；
 * deleted 是逻辑删除标记，普通查询由 MyBatis-Plus 自动过滤，但编号对齐必须读到已删除记录。
 * exist = false 的字段（负责人/教师/学院名、已支出、进度、状态文案）由 Service 批量回填，仅用于展示。
 */
@Data
@TableName("project")
public class Project {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String code;
    private String name;
    private String type;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String level;
    private Integer leaderId;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Integer teacherId;
    private Integer deptId;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate startDate;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate endDate;
    private BigDecimal budgetTotal;
    private String status;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String summary;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String expected;
    private LocalDateTime applyTime;
    private LocalDateTime approveTime;
    private LocalDateTime finishTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 逻辑删除标记：删除草稿/驳回项目时置 1，保留审批轨迹；MyBatis-Plus 自动过滤。 */
    @JsonIgnore
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String leaderName;
    @TableField(exist = false)
    private String teacherName;
    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private BigDecimal usedAmount;
    @TableField(exist = false)
    private String statusText;

    /** 整体进度：按节点进度平均值计算，仅用于展示 */
    @TableField(exist = false)
    private Integer progress;
}
