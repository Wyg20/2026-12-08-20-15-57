package com.hsbc.demo.module.wealth.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Data;

/** 理财购买请求。 */
@Data
public class PurchaseRequest {

    @NotNull(message = "产品 ID 不能为空")
    private Long productId;

    @NotNull(message = "购买金额不能为空")
    private BigDecimal amount;
}
