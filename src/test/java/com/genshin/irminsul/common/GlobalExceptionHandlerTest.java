package com.genshin.irminsul.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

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
    void unexpectedExceptionReturnsInternalError() {
        ResponseEntity<Result<Void>> response = handler.handleException(new IllegalStateException("boom"));

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(500, response.getBody().getCode());
        assertEquals("服务器内部错误", response.getBody().getMsg());
    }
}
