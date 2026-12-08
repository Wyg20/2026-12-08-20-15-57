package com.hsbc.demo.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Result/ResultCode 一致性与异常码映射测试。 */
class ResultConsistencyTest {

    @Test
    @DisplayName("ResultCode.of 按编码反查，未命中回退 SYSTEM_ERROR")
    void resultCodeLookup() {
        assertEquals(ResultCode.SUCCESS, ResultCode.of(0));
        assertEquals(ResultCode.PARAM_ERROR, ResultCode.of(1001));
        assertEquals(ResultCode.INSUFFICIENT_BALANCE, ResultCode.of(3001));
        assertEquals(ResultCode.LOAN_STATUS_ERROR, ResultCode.of(4001));
        assertEquals(ResultCode.SYSTEM_ERROR, ResultCode.of(-1));
        assertEquals(0, ResultCode.SUCCESS.getCode());
        assertEquals("成功", ResultCode.SUCCESS.getMessage());
    }

    @Test
    @DisplayName("Result 工厂方法填充正确的 code/message/data")
    void resultFactories() {
        Result<String> ok = Result.ok("payload");
        assertEquals(0, ok.getCode());
        assertEquals("成功", ok.getMessage());
        assertEquals("payload", ok.getData());

        assertNull(Result.ok().getData());

        Result<String> fail = Result.fail(ResultCode.PARAM_ERROR);
        assertEquals(1001, fail.getCode());
        assertEquals("参数错误", fail.getMessage());
        assertNull(fail.getData());

        Result<String> custom = Result.fail(ResultCode.INSUFFICIENT_BALANCE, "自定义提示");
        assertEquals(3001, custom.getCode());
        assertEquals("自定义提示", custom.getMessage());

        assertEquals(0, Result.success("x").getCode());
        assertEquals(9999, Result.error(9999, "boom").getCode());
    }

    @Test
    @DisplayName("BusinessException 携带正确的异常码与提示语")
    void businessExceptionCarriesCode() {
        BusinessException ex = new BusinessException(ResultCode.CARD_STATUS_ERROR, "卡已冻结");
        assertEquals(3002, ex.getCode());
        assertEquals("卡已冻结", ex.getMessage());
    }
}
