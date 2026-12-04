package com.urpms.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * ProjectStatus 的映射与解析行为。
 *
 * 覆盖三类输入：已知状态返回中文名、未知字符串原样返回（给历史数据兜底）、
 * 空值返回空串；of() 对非法值抛异常，避免静默返回 null 让上层出错。
 */
class ProjectStatusTest {

    @Test
    /** 中文名映射：未知值原样返回，null 返回空串。 */
    void textOfKnownAndUnknown() {
        assertEquals("执行中", ProjectStatus.textOf("RUNNING"));
        assertEquals("自定义状态", ProjectStatus.textOf("自定义状态"));
        assertEquals("", ProjectStatus.textOf(null));
    }

    @Test
    /** 解析：合法状态返回枚举，非法值抛 IllegalArgumentException。 */
    void ofKnownAndUnknown() {
        assertEquals(ProjectStatus.FINISHED, ProjectStatus.of("FINISHED"));
        assertThrows(IllegalArgumentException.class, () -> ProjectStatus.of("UNKNOWN"));
    }
}
