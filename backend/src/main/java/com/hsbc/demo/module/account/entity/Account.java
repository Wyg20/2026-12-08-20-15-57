package com.hsbc.demo.module.account.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 账户实体，对应 account 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Account {

    private Long id;
    private String accountNo;
    private Long userId;
    private String accountType;
    private BigDecimal balance;
    private String currency;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
