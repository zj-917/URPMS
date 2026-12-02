package com.urpms.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProjectStatusTest {

    @Test
    void textOfKnownAndUnknown() {
        assertEquals("执行中", ProjectStatus.textOf("RUNNING"));
        assertEquals("自定义状态", ProjectStatus.textOf("自定义状态"));
        assertEquals("", ProjectStatus.textOf(null));
    }

    @Test
    void ofKnownAndUnknown() {
        assertEquals(ProjectStatus.FINISHED, ProjectStatus.of("FINISHED"));
        assertThrows(IllegalArgumentException.class, () -> ProjectStatus.of("UNKNOWN"));
    }
}
