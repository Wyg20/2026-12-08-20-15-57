package com.hsbc.demo.module.user.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import lombok.Data;

/** 用户信息展示对象：身份证与手机号在此层脱敏。 */
@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String realName;
    private String idCard;
    private String phone;
    private String roleCode;
    private String kycStatus;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
