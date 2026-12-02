package com.urpms.enums;

/** 项目状态机：状态取值与合法迁移集中在此定义，避免散落在业务代码里。 */
public enum ProjectStatus {

    DRAFT("草稿"),
    PENDING_TEACHER("待指导教师审核"),
    PENDING_ADMIN("待科研处审批"),
    RUNNING("执行中"),
    PENDING_FINISH("待结题"),
    FINISHED("已结题"),
    REJECTED("已驳回"),
    TERMINATED("已终止");

    private final String text;

    ProjectStatus(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public static String textOf(String code) {
        if (code == null) {
            return "";
        }
        for (ProjectStatus s : values()) {
            if (s.name().equals(code)) {
                return s.text;
            }
        }
        return code;
    }

    public static ProjectStatus of(String code) {
        for (ProjectStatus s : values()) {
            if (s.name().equals(code)) {
                return s;
            }
        }
        throw new IllegalArgumentException("未知状态：" + code);
    }
}
