package com.hsbc.demo.module.card.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.Data;

/** 银行卡展示对象：卡号脱敏。 */
@Data
public class CardVO {

    private Long id;
    private String cardNo;
    private Long accountId;
    private String accountNo;
    private String cardType;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime bindTime;
}
