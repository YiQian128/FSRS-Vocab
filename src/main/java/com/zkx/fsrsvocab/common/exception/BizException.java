package com.zkx.fsrsvocab.common.exception;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import lombok.Getter;
/**
 * BizException：业务异常。
 * <p>
 * 只携带 ErrorCode，不携带敏感堆栈信息给前端；由 GlobalExceptionHandler 统一转换为 ApiResponse。
 */


@Getter
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode);
    }

    public static BizException of(ErrorCode errorCode, String message) {
        return new BizException(errorCode, message);
    }
}
