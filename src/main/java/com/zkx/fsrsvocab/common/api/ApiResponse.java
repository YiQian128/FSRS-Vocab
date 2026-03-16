package com.zkx.fsrsvocab.common.api;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * ApiResponse：统一的接口响应包裹结构。
 * <p>
 * 约定字段：
 * <ul>
 *   <li>code：业务错误码（0 表示成功，其余见 ErrorCode）。</li>
 *   <li>message：人类可读的提示信息。</li>
 *   <li>data：成功时的返回数据；失败时通常为 null。</li>
 * </ul>
 */


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {


    private int code;


    private String message;


    private T data;

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(ErrorCode.OK.getCode(), ErrorCode.OK.getMessage(), data);
    }

    public static <T> ApiResponse<T> ok() {
        return ok(null);
    }

    public static <T> ApiResponse<T> fail(ErrorCode errorCode) {
        return new ApiResponse<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    public static <T> ApiResponse<T> fail(ErrorCode errorCode, String overrideMessage) {
        return new ApiResponse<>(errorCode.getCode(), overrideMessage, null);
    }
}
