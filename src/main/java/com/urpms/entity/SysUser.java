package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户账号，对应 sys_user，学生 / 教师 / 科研处三种角色共用一张表。
 *
 * password 存加盐摘要（PasswordUtil），不是明文；status = 1 正常、0 停用，
 * 停用后拦截器会在下一次请求时直接注销会话。deptId 决定学生能申报到哪个学院。
 * 姓名、角色、学院由管理员维护，本人只能改职称与联系方式。
 */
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
