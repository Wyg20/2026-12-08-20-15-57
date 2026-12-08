package com.hsbc.demo.module.account.dto;

import lombok.Data;

/** 开户请求：默认开立借记账户并自动生成银行卡。 */
@Data
public class OpenAccountRequest {

    /** 卡类型：DEBIT（默认）/ CREDIT。 */
    private String cardType = "DEBIT";
}
