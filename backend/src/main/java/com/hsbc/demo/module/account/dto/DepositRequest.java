package com.hsbc.demo.module.account.dto;

import java.math.BigDecimal;
import lombok.Data;

/** 存款请求。 */
@Data
public class DepositRequest {

    /** 账户 ID（与 cardNo 二选一，优先 accountId）。 */
    private Long accountId;

    /** 卡号（可选，提供时校验卡状态）。 */
    private String cardNo;

    private BigDecimal amount;
}
