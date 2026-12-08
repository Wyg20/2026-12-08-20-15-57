package com.hsbc.demo.module.loan.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 等额本息还款计划实体，对应 repayment_schedule 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RepaymentSchedule {

    private Long id;
    private Long loanId;
    private Integer termIndex;
    private BigDecimal principal;
    private BigDecimal interest;
    private BigDecimal totalPayment;
    private BigDecimal remainingPrincipal;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate dueDate;

    private String status;
}
