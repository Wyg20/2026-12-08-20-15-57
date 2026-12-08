package com.hsbc.demo.module.transaction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 交易流水实体，对应 transaction_record 表；流水只追加不修改。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionRecord {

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
