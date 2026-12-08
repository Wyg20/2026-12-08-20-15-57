package com.hsbc.demo.module.account.dto;

import java.math.BigDecimal;
import lombok.Data;

/**
 * 转账请求。
 *
 * <p>转出方可用 fromAccountId 或 fromCardNo；转入方可用 toAccountNo 或 toCardNo。</p>
 */
@Data
public class TransferRequest {

    private Long fromAccountId;
    private String fromCardNo;
    private String toAccountNo;
    private String toCardNo;
    private BigDecimal amount;
    private String remark;
}
