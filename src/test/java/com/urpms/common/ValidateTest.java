package com.urpms.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidateTest {

    @Test
    void moneyAcceptsZeroAndTwoDecimals() {
        Validate.money(new BigDecimal("0.00"), "金额", true);
        Validate.money(new BigDecimal("100.50"), "金额", false);
        Validate.money(new BigDecimal("100.000"), "金额", false);
    }

    @Test
    void moneyRejectsNegativeZeroAndThreeDecimals() {
        assertThrows(BizException.class, () -> Validate.money(new BigDecimal("-1"), "金额", true));
        assertThrows(BizException.class, () -> Validate.money(BigDecimal.ZERO, "金额", false));
        assertThrows(BizException.class, () -> Validate.money(new BigDecimal("1.234"), "金额", false));
    }

    @Test
    void maxLenRejectsOverLimit() {
        Validate.maxLen("abc", 3, "名称");
        assertThrows(BizException.class, () -> Validate.maxLen("abcd", 3, "名称"));
        Validate.maxLen(null, 3, "名称");
    }

    @Test
    void trimToNullWorks() {
        assertNull(Validate.trimToNull(null));
        assertNull(Validate.trimToNull("   "));
        assertEquals("abc", Validate.trimToNull("  abc  "));
    }
}
