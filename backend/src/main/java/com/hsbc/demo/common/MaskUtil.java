package com.hsbc.demo.common;

/** 展示层脱敏工具：数据库存储完整值，仅对外输出脱敏串。 */
public final class MaskUtil {

    private MaskUtil() {
    }

    /** 卡号：6222021234567890001 → 6222********0001。 */
    public static String maskCardNo(String cardNo) {
        return maskMiddle(cardNo, 4, 4);
    }

    /** 身份证：310101199001011234 → 310101********1234。 */
    public static String maskIdCard(String idCard) {
        return maskMiddle(idCard, 6, 4);
    }

    /** 手机号：13800138000 → 138****8000。 */
    public static String maskPhone(String phone) {
        return maskMiddle(phone, 3, 4);
    }

    private static String maskMiddle(String value, int prefixKeep, int suffixKeep) {
        if (value == null || value.length() <= prefixKeep + suffixKeep) {
            return value;
        }
        int starCount = value.length() - prefixKeep - suffixKeep;
        return value.substring(0, prefixKeep)
                + "*".repeat(starCount)
                + value.substring(value.length() - suffixKeep);
    }
}
