package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
