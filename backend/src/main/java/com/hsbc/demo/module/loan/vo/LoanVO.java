package com.hsbc.demo.module.loan.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 贷款展示对象。 */
@Data
public class LoanVO {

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
