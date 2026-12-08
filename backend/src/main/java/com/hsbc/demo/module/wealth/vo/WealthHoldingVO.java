package com.hsbc.demo.module.wealth.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 理财持仓展示对象。 */
@Data
public class WealthHoldingVO {

    private Long id;
    private Long productId;
    private String productName;
    private BigDecimal amount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime purchaseTime;

    private String status;
}
