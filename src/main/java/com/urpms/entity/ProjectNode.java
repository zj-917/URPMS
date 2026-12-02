package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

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
