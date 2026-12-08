package com.hsbc.demo.module.account.dto;

import java.math.BigDecimal;
import lombok.Data;

/** 取款请求：accountId 与 cardNo 至少提供其一。 */
@Data
public class WithdrawRequest {

    private Long accountId;
    private String cardNo;
    private BigDecimal amount;
}
