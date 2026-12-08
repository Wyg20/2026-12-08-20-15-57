package com.hsbc.demo.module.card.dto;

import lombok.Data;

/** 绑卡 / 信用卡申请请求。 */
@Data
public class BindCardRequest {

    /** 绑定账户 ID（不传时取用户第一个 ACTIVE 借记账户）。 */
    private Long accountId;

    /** 卡类型：DEBIT（默认）/ CREDIT。 */
    private String cardType = "DEBIT";

    /** 可选：指定卡号，不传则自动生成。 */
    private String cardNo;
}
