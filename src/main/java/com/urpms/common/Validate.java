package com.urpms.common;

import java.math.BigDecimal;

/** 轻量字段校验工具，统一业务异常文案。 */
public final class Validate {

    /** DECIMAL(12,2) 能表示的最大金额 */
    public static final BigDecimal MONEY_MAX = new BigDecimal("9999999999.99");

    private Validate() {
    }

/** 长度上限校验：null 视为通过，超限抛业务异常并带上字段名。 */
    public static void maxLen(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw new BizException(field + "最多 " + max + " 个字符");
        }
    }

/** 去首尾空白，空串归一为 null，便于后续统一判空。 */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    /** 金额校验：非空、非负、最多两位小数、不超过 DECIMAL(12,2) 上限。 */
    public static void money(BigDecimal value, String field, boolean allowZero) {
        if (value == null) {
            throw new BizException(field + "不能为空");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(field + "不能为负数");
        }
        if (!allowZero && value.compareTo(BigDecimal.ZERO) == 0) {
            throw new BizException(field + "必须大于 0");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new BizException(field + "最多保留两位小数");
        }
        if (value.compareTo(MONEY_MAX) > 0) {
            throw new BizException(field + "超出系统可处理的上限");
        }
    }
}
