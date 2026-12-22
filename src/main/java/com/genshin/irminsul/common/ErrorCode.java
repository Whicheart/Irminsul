package com.genshin.irminsul.common;

/**
 * 统一错误码，code 同时作为 HTTP 状态码
 */
public enum ErrorCode {
    INVALID_PARAMETER(400, "请求参数不合法"),
    UNAUTHORIZED(401, "设备会话无效或已失效"),
    AVATAR_NOT_FOUND(404, "角色不存在"),
    WEAPON_NOT_FOUND(404, "武器不存在"),
    RELIQUARY_NOT_FOUND(404, "圣遗物套装不存在"),
    MONSTER_NOT_FOUND(404, "敌对生物不存在"),
    RESOURCE_NOT_FOUND(404, "资源不存在"),
    UID_NOT_FOUND(404, "UID不存在"),
    UID_NOT_BOUND(404, "账号未绑定该 UID"),
    SYNC_CODE_INVALID(404, "同步码无效"),
    CURRENT_UID_UNAVAILABLE(404, "当前没有可查看的 UID"),
    CHARACTER_DATA_NOT_FOUND(404, "角色数据不存在"),
    BACKPACK_ARTIFACT_NOT_FOUND(404, "圣遗物不存在"),
    UID_ALREADY_BOUND(409, "该 UID 已绑定"),
    UID_LIMIT_REACHED(409, "最多绑定 5 个 UID"),
    SHOWCASE_UNAVAILABLE(422, "更新失败，请确认打开详情并等待三分钟后再试"),
    REFRESH_TOO_FREQUENT(429, "刷新过于频繁，请稍后再试"),
    ENKA_UNAVAILABLE(502, "更新失败，当前Enka服务错误或不可用"),
    REFRESH_INTERNAL_ERROR(500, "业务错误，请联系管理员"),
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
