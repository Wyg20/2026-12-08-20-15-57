package com.hsbc.demo.module.wealth.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 理财持仓实体，对应 wealth_holding 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WealthHolding {

    private Long id;
    private Long userId;
    private Long productId;
    private BigDecimal amount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime purchaseTime;

    private String status;
}
