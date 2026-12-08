package com.hsbc.demo.module.card.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.hsbc.demo.common.MaskUtil;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 银行卡实体，对应 bank_card 表；卡号完整入库，仅展示时脱敏。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BankCard {

    private Long id;
    private String cardNo;
    private Long accountId;
    private Long userId;
    private String cardType;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime bindTime;

    /** 输出脱敏卡号，如 6222********0001。 */
    public String maskedCardNo() {
        return MaskUtil.maskCardNo(cardNo);
    }
}
