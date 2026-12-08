package com.hsbc.demo.module.loan.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hsbc.demo.common.BusinessException;
import com.hsbc.demo.common.ResultCode;
import com.hsbc.demo.module.loan.entity.Loan;
import com.hsbc.demo.module.loan.entity.RepaymentSchedule;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 等额本息还款计划单元测试。
 *
 * <p>期望值由标准等额本息公式独立计算（本金 120000、年利率 6%、12 期，月利率 0.5%）：
 * 月供 = P*r*(1+r)^n / ((1+r)^n - 1) = 10327.97；末期补齐尾差使本金合计恰为 120000.00。</p>
 */
class LoanScheduleTest {

    private final LoanServiceImpl service = new LoanServiceImpl(null, null, null, null);

    private Loan loan(BigDecimal amount, int terms, String annualRate) {
        Loan loan = new Loan();
        loan.setId(1L);
        loan.setAmount(amount);
        loan.setTermMonths(terms);
        loan.setAnnualRate(new BigDecimal(annualRate));
        return loan;
    }

    private BigDecimal sumPrincipal(List<RepaymentSchedule> schedules) {
        BigDecimal sum = BigDecimal.ZERO;
        for (RepaymentSchedule schedule : schedules) {
            sum = sum.add(schedule.getPrincipal());
        }
        return sum.setScale(2);
    }

    @Test
    @DisplayName("12万/6%/12期：期数、已知月供、本金利息拆分与尾差补齐全部正确")
    void standardAnnuitySchedule() {
        // Act
        List<RepaymentSchedule> schedules = service.buildSchedule(loan(new BigDecimal("120000"), 12, "6.0000"));

        // Assert —— 期数与首期已知期望值
        assertEquals(12, schedules.size());
        RepaymentSchedule first = schedules.get(0);
        assertEquals(1, first.getTermIndex());
        assertEquals(new BigDecimal("9727.97"), first.getPrincipal(), "首期本金");
        assertEquals(new BigDecimal("600.00"), first.getInterest(), "首期利息 = 120000*0.5%");
        assertEquals(new BigDecimal("10327.97"), first.getTotalPayment(), "标准等额本息月供");
        assertEquals(new BigDecimal("110272.03"), first.getRemainingPrincipal());
        assertEquals("PENDING", first.getStatus());
        assertNotNull(first.getDueDate());

        // 第二期：利息随剩余本金递减
        RepaymentSchedule second = schedules.get(1);
        assertEquals(new BigDecimal("9776.61"), second.getPrincipal());
        assertEquals(new BigDecimal("551.36"), second.getInterest());

        // 末期尾差补齐
        RepaymentSchedule last = schedules.get(11);
        assertEquals(new BigDecimal("10276.61"), last.getPrincipal());
        assertEquals(new BigDecimal("51.38"), last.getInterest());
        assertEquals(new BigDecimal("10327.99"), last.getTotalPayment());
        assertEquals(new BigDecimal("0.00"), last.getRemainingPrincipal(), "还清后剩余本金必须为 0");

        // 合计校验：本金合计 == 贷款本金，利息合计 == 3935.66
        assertEquals(new BigDecimal("120000.00"), sumPrincipal(schedules), "本金合计须等于贷款本金（尾差补齐）");
        BigDecimal sumInterest = BigDecimal.ZERO;
        for (RepaymentSchedule schedule : schedules) {
            sumInterest = sumInterest.add(schedule.getInterest());
        }
        assertEquals(new BigDecimal("3935.66"), sumInterest.setScale(2));

        // 单调性：利息逐期递减、本金逐期递增
        for (int i = 1; i < schedules.size(); i++) {
            assertTrue(schedules.get(i).getInterest().compareTo(schedules.get(i - 1).getInterest()) <= 0,
                    "利息应逐期递减");
            assertTrue(schedules.get(i).getPrincipal().compareTo(schedules.get(i - 1).getPrincipal()) >= 0,
                    "本金应逐期递增");
        }
    }

    @Test
    @DisplayName("零利率：每期利息为 0，本金均分且合计精确")
    void zeroInterestSchedule() {
        List<RepaymentSchedule> schedules = service.buildSchedule(loan(new BigDecimal("12000"), 12, "0"));

        assertEquals(12, schedules.size());
        for (RepaymentSchedule schedule : schedules) {
            assertEquals(new BigDecimal("0.00"), schedule.getInterest());
        }
        assertEquals(new BigDecimal("1000.00"), schedules.get(0).getTotalPayment());
        assertEquals(new BigDecimal("12000.00"), sumPrincipal(schedules));
        assertEquals(new BigDecimal("0.00"), schedules.get(11).getRemainingPrincipal());
    }

    @Test
    @DisplayName("单期贷款：利息按期初本金*月利率计算，一次还清")
    void singleTermSchedule() {
        List<RepaymentSchedule> schedules = service.buildSchedule(loan(new BigDecimal("1000"), 1, "12"));

        assertEquals(1, schedules.size());
        assertEquals(new BigDecimal("1000.00"), schedules.get(0).getPrincipal());
        assertEquals(new BigDecimal("10.00"), schedules.get(0).getInterest(), "1000*1%=10");
        assertEquals(new BigDecimal("0.00"), schedules.get(0).getRemainingPrincipal());
    }

    @Test
    @DisplayName("非法期数抛出 PARAM_ERROR")
    void invalidTermRejected() {
        BusinessException zero = assertThrows(BusinessException.class,
                () -> service.buildSchedule(loan(new BigDecimal("1000"), 0, "6")));
        assertEquals(ResultCode.PARAM_ERROR.getCode(), zero.getCode());

        assertThrows(BusinessException.class,
                () -> service.buildSchedule(loan(new BigDecimal("1000"), -3, "6")));
    }
}
