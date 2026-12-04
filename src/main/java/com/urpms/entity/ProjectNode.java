package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

/**
 * 项目里程碑节点，对应 project_node。
 *
 * 结题前置条件：至少一个节点且全部 done = 1。actualDate 为空表示尚未完成，
 * progress 是节点自评百分比，项目整体进度按节点平均值计算（不落库）。
 */
@Data
@TableName("project_node")
public class ProjectNode {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer projectId;
    private String name;
    private LocalDate planDate;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate actualDate;
    private Integer progress;
    private Integer done;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String remark;
}
