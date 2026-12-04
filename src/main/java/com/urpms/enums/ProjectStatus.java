package com.urpms.enums;

/**
 * 项目状态机：8 个状态与中文名在这里统一。
 *
 * 状态值以枚举名落库（project.status），但迁移规则不放在枚举里，
 * 全部集中在 ProjectService，避免规则与流程代码分离。
 * 前端 fmt.statusType 维护着同一套「状态 → 颜色」映射，新增状态必须两处同步，
 * 否则页面会退化成默认灰标。
 */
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

/** 中文名，用于日志、审批轨迹与前端提示。 */
    public String getText() {
        return text;
    }

/** 状态码转中文名：未知值原样返回、null 返回空串，避免历史数据把页面搞崩。 */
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

/** 状态码转枚举：非法值抛 IllegalArgumentException，调用方需保证输入可信。 */
    public static ProjectStatus of(String code) {
        for (ProjectStatus s : values()) {
            if (s.name().equals(code)) {
                return s;
            }
        }
        throw new IllegalArgumentException("未知状态：" + code);
    }
}
