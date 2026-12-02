package com.urpms.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;

@Data
public class SessionUser implements Serializable {
    private Integer id;
    private String username;
    private String realName;
    private String role;
    private Integer deptId;
    private String deptName;

    @JsonIgnore
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    @JsonIgnore
    public boolean isTeacher() {
        return "TEACHER".equals(role);
    }

    @JsonIgnore
    public boolean isStudent() {
        return "STUDENT".equals(role);
    }
}
