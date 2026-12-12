package com.genshin.irminsul.common;

/**
 * 统一错误码，code 同时作为 HTTP 状态码
 */
public enum ErrorCode {
    INVALID_PARAMETER(400, "请求参数不合法"),
    AVATAR_NOT_FOUND(404, "角色不存在"),
    WEAPON_NOT_FOUND(404, "武器不存在"),
    RELIQUARY_NOT_FOUND(404, "圣遗物套装不存在"),
    MONSTER_NOT_FOUND(404, "敌对生物不存在"),
    RESOURCE_NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),
    INTERNAL_ERROR(500, "服务器内部错误");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
