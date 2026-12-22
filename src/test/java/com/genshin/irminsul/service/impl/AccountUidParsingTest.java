package com.genshin.irminsul.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.genshin.irminsul.common.BizException;
import org.junit.jupiter.api.Test;

/** 账号 UID 格式解析测试 */
class AccountUidParsingTest {

    /**
     * 去空白后为 9 位数字时解析成功
     */
    @Test
    void acceptsNineDigitUid() {
        assertEquals(618285856, AccountServiceImpl.parseUid(" 618285856 "));
    }

    /**
     * 非 9 位数字时按请求参数不合法处理
     */
    @Test
    void rejectsInvalidUid() {
        assertThrows(BizException.class, () -> AccountServiceImpl.parseUid("12345"));
        assertThrows(BizException.class, () -> AccountServiceImpl.parseUid("abcdefghi"));
        assertThrows(BizException.class, () -> AccountServiceImpl.parseUid(null));
    }
}
