package com.hsbc.demo.module.wealth.vo;

import java.math.BigDecimal;
import lombok.Data;

/** 理财产品展示对象。 */
@Data
public class WealthVO {

    private Long id;
    private String productCode;
    private String name;
    private BigDecimal annualRate;
    private Integer termDays;
    private BigDecimal minAmount;
    private String riskLevel;
    private String status;
}
