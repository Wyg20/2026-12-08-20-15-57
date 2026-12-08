package com.hsbc.demo.module.wealth.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 理财产品实体，对应 wealth_product 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WealthProduct {

    private Long id;
    private String productCode;
    private String name;
    private BigDecimal annualRate;
    private Integer termDays;
    private BigDecimal minAmount;
    private String riskLevel;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
