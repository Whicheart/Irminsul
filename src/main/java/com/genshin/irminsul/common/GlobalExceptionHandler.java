package com.genshin.irminsul.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理：业务异常按其错误码返回，参数校验失败返回 400，其余统一兜底为 500
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    // 业务异常与参数异常记 warn，未预期异常记 error 并输出完整堆栈
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理业务异常，HTTP 状态与业务错误码保持一致
     *
     * @param e 业务异常
     * @return 统一错误响应，data 为 null
     */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Void>> handleBiz(BizException e) {
        ErrorCode errorCode = e.getErrorCode();
        log.warn("业务异常: code={}, message={}", errorCode.getCode(), e.getMessage());
        return ResponseEntity.status(errorCode.getCode()).body(Result.error(errorCode));
    }

    /**
     * 处理参数类型转换失败
     *
     * @param e 参数类型不匹配异常
     * @return 400 统一响应
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("参数类型不匹配: name={}, value={}", e.getName(), e.getValue());
        return invalidParameter();
    }

    /**
     * 处理 Controller 方法参数校验失败
     *
     * @param e 方法参数校验异常
     * @return 400 统一响应
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Result<Void>> handleMethodValidation(HandlerMethodValidationException e) {
        log.warn("参数校验失败: {}", e.getMessage());
        return invalidParameter();
    }

    /**
     * 处理方法级约束校验失败
     *
     * @param e 约束违反异常
     * @return 400 统一响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation(ConstraintViolationException e) {
        log.warn("参数校验失败: {}", e.getMessage());
        return invalidParameter();
    }

    /**
     * 处理请求体无法解析或缺失
     *
     * @param e 请求体解析异常
     * @return 400 统一响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMessage());
        return invalidParameter();
    }

    /**
     * 处理请求体字段校验失败
     *
     * @param e 请求体校验异常
     * @return 400 统一响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleBodyValidation(MethodArgumentNotValidException e) {
        log.warn("请求体校验失败: {}", e.getMessage());
        return invalidParameter();
    }

    /**
     * 处理未知路径，避免被兜底成 500
     *
     * @param e 资源不存在异常
     * @return 404 统一响应
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Void>> handleNoResource(NoResourceFoundException e) {
        log.warn("资源不存在: {}", e.getResourcePath());
        return ResponseEntity.status(ErrorCode.RESOURCE_NOT_FOUND.getCode())
                .body(Result.error(ErrorCode.RESOURCE_NOT_FOUND));
    }

    /**
     * 处理不支持的请求方法
     *
     * @param e 方法不支持异常
     * @return 405 统一响应
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("请求方法不支持: {}", e.getMethod());
        return ResponseEntity.status(ErrorCode.METHOD_NOT_ALLOWED.getCode())
                .body(Result.error(ErrorCode.METHOD_NOT_ALLOWED));
    }

    /**
     * 兜底处理未预期异常，避免堆栈直接暴露给客户端
     *
     * @param e 未捕获异常
     * @return 错误码 500 的统一响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception e) {
        log.error("未捕获异常", e);
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getCode()).body(Result.error(ErrorCode.INTERNAL_ERROR));
    }

    private ResponseEntity<Result<Void>> invalidParameter() {
        return ResponseEntity.status(ErrorCode.INVALID_PARAMETER.getCode())
                .body(Result.error(ErrorCode.INVALID_PARAMETER));
    }
}
