package com.urpms.dto;

import lombok.Data;

/** 个人中心可编辑字段：姓名、角色、学院由管理员维护，本人只能改这些。 */
@Data
public class ProfileForm {
    private String title;
    private String email;
    private String phone;
}
