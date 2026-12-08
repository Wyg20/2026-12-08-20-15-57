package com.hsbc.demo.common;

import java.io.Serializable;
import lombok.Data;

/**
 * 统一响应体。
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> implements Serializable {

    private int code;
    private String message;
    private T data;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        Result<T> result = new Result<>();
        result.setCode(ResultCode.SUCCESS.getCode());
        result.setMessage(ResultCode.SUCCESS.getMessage());
        result.setData(data);
        return result;
    }

    public static <T> Result<T> fail(int code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        return result;
    }

    public static <T> Result<T> fail(ResultCode resultCode) {
        return fail(resultCode.getCode(), resultCode.getMessage());
    }

    public static <T> Result<T> fail(ResultCode resultCode, String message) {
        return fail(resultCode.getCode(), message);
    }

    /** 兼容类图中的命名。 */
    public static <T> Result<T> success(T data) {
        return ok(data);
    }

    /** 兼容类图中的命名。 */
    public static <T> Result<T> error(int code, String message) {
        return fail(code, message);
    }
}
