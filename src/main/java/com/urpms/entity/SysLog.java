package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志，对应 sys_log，只增不改。
 *
 * 由 SystemService.log 在关键写操作后写入，记录操作人、动作、对象与来源 IP，
 * 供科研处追溯「谁在什么时候改了什么」。业务表不依赖它，清空日志不影响数据一致性。
 */
@Data
@TableName("sys_log")
public class SysLog {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private String username;
    private String action;
    private String target;
    private String ip;
    private LocalDateTime createTime;
}
