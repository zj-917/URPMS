package com.urpms.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;

/**
 * 会话中的用户快照，登录时写入 session，之后每个请求由拦截器按数据库刷新后覆盖。
 *
 * 只保留鉴权与展示需要的字段，不含口令；isAdmin / isTeacher / isStudent 加了 @JsonIgnore，
 * 避免被序列化成多余字段返回给前端。
 */
@Data
public class SessionUser implements Serializable {
    private Integer id;
    private String username;
    private String realName;
    private String role;
    private Integer deptId;
    private String deptName;

    @JsonIgnore
/** 是否科研处管理员。 */
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    @JsonIgnore
/** 是否教师角色。 */
    public boolean isTeacher() {
        return "TEACHER".equals(role);
    }

    @JsonIgnore
/** 是否学生角色。 */
    public boolean isStudent() {
        return "STUDENT".equals(role);
    }
}
