package com.genshin.irminsul.util;

import java.util.regex.Pattern;

/** UID 文本解析工具 */
public final class UidUtil {

    // 9 位数字 UID 校验规则
    private static final Pattern UID_PATTERN = Pattern.compile("[0-9]{9}");

    private UidUtil() {}

    /**
     * 解析 UID 文本，合法时返回整数 UID，格式不合法时返回 null
     *
     * @param uid 9 位原神 UID 文本
     * @return 整数 UID；格式不合法时为 null
     */
    public static Integer parseUid(String uid) {
        if (uid == null) {
            return null;
        }
        String trimmedUid = uid.trim();
        if (!UID_PATTERN.matcher(trimmedUid).matches()) {
            return null;
        }
        return Integer.parseInt(trimmedUid);
    }
}
