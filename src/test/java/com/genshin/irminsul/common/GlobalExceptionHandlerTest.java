package com.genshin.irminsul.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void bizExceptionUsesErrorCodeAsHttpStatus() {
        ResponseEntity<Result<Void>> response = handler.handleBiz(new BizException(ErrorCode.AVATAR_NOT_FOUND));

        assertEquals(404, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getCode());
        assertEquals("角色不存在", response.getBody().getMsg());
    }

    @Test
    void typeMismatchReturnsBadRequest() {
        MethodArgumentTypeMismatchException exception = new MethodArgumentTypeMismatchException(
                "abc", Integer.class, "id", null, new NumberFormatException("abc"));

        ResponseEntity<Result<Void>> response = handler.handleTypeMismatch(exception);

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getCode());
        assertEquals("请求参数不合法", response.getBody().getMsg());
    }

    @Test
    void unexpectedExceptionReturnsInternalError() {
        ResponseEntity<Result<Void>> response = handler.handleException(new IllegalStateException("boom"));

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(500, response.getBody().getCode());
        assertEquals("服务器内部错误", response.getBody().getMsg());
    }
}
