package com.hsbc.demo.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 金额工具：全链路 BigDecimal，统一两位小数 HALF_UP。 */
public final class MoneyUtil {

    public static final int SCALE = 2;

    private MoneyUtil() {
    }

    /** 统一保留两位小数，四舍五入。null 按 0 处理。 */
    public static BigDecimal scale(BigDecimal amount) {
        BigDecimal source = amount == null ? BigDecimal.ZERO : amount;
        return source.setScale(SCALE, RoundingMode.HALF_UP);
    }

    /** 校验金额：非 null、大于 0、小数位不超过 2。 */
    public static boolean isValidAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        return amount.stripTrailingZeros().scale() <= SCALE;
    }

    /** 校验并要求合法金额，否则抛参数错误。 */
    public static BigDecimal requireValidAmount(BigDecimal amount) {
        if (!isValidAmount(amount)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "金额必须大于 0 且最多两位小数");
        }
        return scale(amount);
    }

    /** 安全加法。 */
    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return scale((a == null ? BigDecimal.ZERO : a).add(b == null ? BigDecimal.ZERO : b));
    }

    /** 安全减法。 */
    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return scale((a == null ? BigDecimal.ZERO : a).subtract(b == null ? BigDecimal.ZERO : b));
    }
}
