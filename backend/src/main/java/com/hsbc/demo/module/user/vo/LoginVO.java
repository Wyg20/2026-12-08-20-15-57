package com.hsbc.demo.module.user.vo;

import lombok.Data;

/** 登录结果：Token + 用户信息 + 角色。 */
@Data
public class LoginVO {

    private String token;
    private UserInfoVO userInfo;
    private String role;
}
