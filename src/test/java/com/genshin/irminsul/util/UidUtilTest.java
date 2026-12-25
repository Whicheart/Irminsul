package com.genshin.irminsul.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** UID 文本解析测试 */
class UidUtilTest {

    /**
     * 去空白后为 9 位数字时解析成功
     */
    @Test
    void acceptsNineDigitUid() {
        assertEquals(Integer.valueOf(618285856), UidUtil.parseUid(" 618285856 "));
    }

    /**
     * 非 9 位数字时返回 null
     */
    @Test
    void rejectsInvalidUid() {
        assertNull(UidUtil.parseUid("12345"));
        assertNull(UidUtil.parseUid("abcdefghi"));
        assertNull(UidUtil.parseUid(null));
    }
}
