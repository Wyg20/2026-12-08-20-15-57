package com.hsbc.demo.module.support.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 电话银行回拨工单实体，对应 callback_ticket 表。 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CallbackTicket {

    private Long id;
    private String phone;
    private String subject;
    private String status;
    private String assignee;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
