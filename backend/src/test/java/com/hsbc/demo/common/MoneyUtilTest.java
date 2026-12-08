package com.hsbc.demo.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** MoneyUtil 单元测试：BigDecimal 精度、HALF_UP 舍入与金额校验。 */
class MoneyUtilTest {

    @Test
    @DisplayName("scale 使用 HALF_UP 保留两位小数，null 按 0 处理")
    void scaleUsesHalfUp() {
        assertEquals(new BigDecimal("1.01"), MoneyUtil.scale(new BigDecimal("1.005")));
        assertEquals(new BigDecimal("2.68"), MoneyUtil.scale(new BigDecimal("2.675")));
        assertEquals(new BigDecimal("-1.01"), MoneyUtil.scale(new BigDecimal("-1.005")));
        assertEquals(new BigDecimal("0.00"), MoneyUtil.scale(null));
        assertEquals(2, MoneyUtil.scale(new BigDecimal("5")).scale());
    }

    @Test
    @DisplayName("isValidAmount 仅接受大于 0 且小数位不超过 2 的金额")
    void isValidAmount() {
        assertTrue(MoneyUtil.isValidAmount(new BigDecimal("100")));
        assertTrue(MoneyUtil.isValidAmount(new BigDecimal("0.01")));
        assertTrue(MoneyUtil.isValidAmount(new BigDecimal("100.50")));

        assertFalse(MoneyUtil.isValidAmount(null));
        assertFalse(MoneyUtil.isValidAmount(BigDecimal.ZERO));
        assertFalse(MoneyUtil.isValidAmount(new BigDecimal("-1")));
        assertFalse(MoneyUtil.isValidAmount(new BigDecimal("1.234")));
        assertFalse(MoneyUtil.isValidAmount(new BigDecimal("0.001")));
    }

    @Test
    @DisplayName("requireValidAmount 对非法金额抛出 PARAM_ERROR 业务异常")
    void requireValidAmountRejectsInvalid() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> MoneyUtil.requireValidAmount(new BigDecimal("1.234")));
        assertEquals(ResultCode.PARAM_ERROR.getCode(), ex.getCode());
        assertEquals(1001, ex.getCode());

        BusinessException negative = assertThrows(BusinessException.class,
                () -> MoneyUtil.requireValidAmount(new BigDecimal("-10")));
        assertEquals(ResultCode.PARAM_ERROR.getCode(), negative.getCode());
    }

    @Test
    @DisplayName("requireValidAmount 对合法金额返回统一的两位小数")
    void requireValidAmountNormalizes() {
        assertEquals(new BigDecimal("88.80"), MoneyUtil.requireValidAmount(new BigDecimal("88.8")));
        assertEquals(new BigDecimal("100.00"), MoneyUtil.requireValidAmount(new BigDecimal("100")));
    }

    @Test
    @DisplayName("add/subtract 对 null 安全且结果统一两位小数")
    void addAndSubtractAreNullSafe() {
        assertEquals(new BigDecimal("10.00"), MoneyUtil.add(new BigDecimal("3.5"), new BigDecimal("6.5")));
        assertEquals(new BigDecimal("3.50"), MoneyUtil.add(new BigDecimal("3.5"), null));
        assertEquals(new BigDecimal("6.50"), MoneyUtil.add(null, new BigDecimal("6.5")));
        assertEquals(new BigDecimal("0.00"), MoneyUtil.add(null, null));
        assertEquals(new BigDecimal("1.00"), MoneyUtil.subtract(new BigDecimal("3.5"), new BigDecimal("2.5")));
        assertEquals(new BigDecimal("-3.50"), MoneyUtil.subtract(null, new BigDecimal("3.5")));
    }
}
