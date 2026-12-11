package com.genshin.irminsul.common;

/**
 * 业务异常，由 GlobalExceptionHandler 统一转换为错误响应
 */
public class BizException extends RuntimeException {
    // 业务错误码与提示
    private final ErrorCode errorCode;

    /**
     * 使用错误码创建业务异常
     *
     * @param errorCode 统一错误码
     */
    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /**
     * 返回错误码
     *
     * @return 统一错误码
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
