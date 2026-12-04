package com.urpms.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Validate 的边界行为。
 *
 * 重点在金额：允许 0（视字段而定）与两位小数，拒绝负数、不允许 0 时拒绝 0、
 * 拒绝三位及以上小数；另外覆盖长度上限与空白串归一。
 */
class ValidateTest {

    @Test
    /** 合法金额：0.00 在允许为 0 时通过，两位小数通过，末尾补零不算超精度。 */
    void moneyAcceptsZeroAndTwoDecimals() {
        Validate.money(new BigDecimal("0.00"), "金额", true);
        Validate.money(new BigDecimal("100.50"), "金额", false);
        Validate.money(new BigDecimal("100.000"), "金额", false);
    }

    @Test
    /** 非法金额：负数、不允许 0 时的 0、三位小数都应抛业务异常。 */
    void moneyRejectsNegativeZeroAndThreeDecimals() {
        assertThrows(BizException.class, () -> Validate.money(new BigDecimal("-1"), "金额", true));
        assertThrows(BizException.class, () -> Validate.money(BigDecimal.ZERO, "金额", false));
        assertThrows(BizException.class, () -> Validate.money(new BigDecimal("1.234"), "金额", false));
    }

    @Test
    /** 长度校验：等于上限通过，超一位拒绝，null 视为合法（是否必填由调用方判断）。 */
    void maxLenRejectsOverLimit() {
        Validate.maxLen("abc", 3, "名称");
        assertThrows(BizException.class, () -> Validate.maxLen("abcd", 3, "名称"));
        Validate.maxLen(null, 3, "名称");
    }

    @Test
    /** 空白归一：null 与纯空白都转为 null，首尾空格被裁掉。 */
    void trimToNullWorks() {
        assertNull(Validate.trimToNull(null));
        assertNull(Validate.trimToNull("   "));
        assertEquals("abc", Validate.trimToNull("  abc  "));
    }
}
