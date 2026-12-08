package com.hsbc.demo.module.account.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 账户展示对象。 */
@Data
public class AccountVO {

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
