package com.hsbc.demo.module.transaction.dto;

import java.time.LocalDateTime;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/** 流水筛选查询参数。 */
@Data
public class TransactionQueryRequest {

    private Long accountId;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endDate;

    private String type;
    private int page = 1;
    private int size = 10;
}
