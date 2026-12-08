package com.hsbc.demo.module.support.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 预约回拨请求。 */
@Data
public class CallbackRequest {

    @NotBlank(message = "手机号不能为空")
    private String phone;

    @NotBlank(message = "咨询主题不能为空")
    private String subject;
}
