package com.hsbc.demo.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 全局异常码与提示语。 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(0, "成功"),
    PARAM_ERROR(1001, "参数错误"),
    UNAUTHORIZED(1002, "未认证或 Token 失效"),
    FORBIDDEN(1003, "无权限"),
    USER_OR_PASSWORD_ERROR(2001, "用户不存在或密码错误"),
    USER_DISABLED(2002, "用户已禁用"),
    KYC_NOT_VERIFIED(2003, "KYC 未完成"),
    INSUFFICIENT_BALANCE(3001, "余额不足"),
    CARD_STATUS_ERROR(3002, "卡状态异常"),
    ACCOUNT_NOT_FOUND(3003, "账户不存在"),
    LOAN_STATUS_ERROR(4001, "贷款状态不允许"),
    WEALTH_ERROR(4002, "理财不在售或低于起购额"),
    SYSTEM_ERROR(9999, "系统异常");

    private final int code;
    private final String message;

    /** 按编码反查枚举，未命中返回 {@link #SYSTEM_ERROR}。 */
    public static ResultCode of(int code) {
        for (ResultCode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return SYSTEM_ERROR;
    }
}
