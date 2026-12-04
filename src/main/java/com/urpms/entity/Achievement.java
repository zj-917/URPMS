package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 科研成果，对应 achievement。
 *
 * project_id 可为空：挂在项目上的成果随项目可见，独立成果按 owner_id 归属。
 * 唯一性由 (project_id, name, type) 约束，Service 层写入前会给出友好提示。
 */
@Data
@TableName("achievement")
public class Achievement {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String name;
    private String type;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String level;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Integer projectId;
    private Integer ownerId;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String author;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate publishDate;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String remark;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String projectName;
    @TableField(exist = false)
    private String ownerName;
}
