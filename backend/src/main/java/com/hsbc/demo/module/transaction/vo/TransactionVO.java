package com.hsbc.demo.module.transaction.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 交易流水展示对象。 */
@Data
public class TransactionVO {

    private Long id;
    private String txNo;
    private Long accountId;
    private String counterpartyAccount;
    private String type;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private String direction;
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
