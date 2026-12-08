package com.hsbc.demo.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 实名认证（KYC）请求。 */
@Data
public class KycRequest {

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    @NotBlank(message = "身份证号不能为空")
    private String idCard;

    @NotBlank(message = "手机号不能为空")
    private String phone;
}
