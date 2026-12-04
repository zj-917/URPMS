package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知公告，对应 sys_notice，由科研处发布。
 *
 * 没有已读回执表，所有登录用户看到同一份列表，按发布时间倒序返回。
 */
@Data
@TableName("sys_notice")
public class SysNotice {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String title;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String content;
    private String publisher;
    private LocalDateTime createTime;
}
