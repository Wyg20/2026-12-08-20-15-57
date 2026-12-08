package com.hsbc.demo.module.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Data;

/** 贷款申请请求。 */
@Data
public class LoanApplyRequest {

    @NotNull(message = "贷款金额不能为空")
    @DecimalMin(value = "0.01", message = "贷款金额必须大于 0")
    private BigDecimal amount;

    @NotNull(message = "贷款期数不能为空")
    @Min(value = 1, message = "贷款期数至少 1 期")
    private Integer termMonths;

    private String purpose;
}
