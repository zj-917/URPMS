package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String username;
    private String password;
    private String realName;
    private String role;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Integer deptId;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String title;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String email;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String phone;
    private Integer status;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String deptName;
}
