package com.hsbc.demo.module.loan.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 贷款实体，对应 loan 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Loan {

    private Long id;
    private String loanNo;
    private Long userId;
    private Long loanAccountId;
    private BigDecimal amount;
    private Integer termMonths;
    private String purpose;
    private BigDecimal annualRate;
    private String status;
    private String approveBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime approveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
