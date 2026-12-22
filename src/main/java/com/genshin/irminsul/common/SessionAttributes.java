package com.genshin.irminsul.common;

/**
 * 请求属性名称常量，用于在会话识别与控制器之间传递当前账号
 */
public final class SessionAttributes {

    // 当前已通过会话校验的账号标识
    public static final String ACCOUNT_ID = "authenticatedAccountId";

    private SessionAttributes() {}
}
