package com.genshin.irminsul.dto.enka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 一次 Enka 获取的结果 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnkaFetchResponse {

    // 本次获取结果
    private Status status;

    // 完整成功时携带的原始响应，其余情况为 null
    private EnkaResponse response;

    // 获取结果分类
    public enum Status {
        // 完整成功，包括 profileUnavailable 为 true 的响应
        SUCCESS,
        // 被本服务的 UID 获取频率限制拒绝
        RATE_LIMITED,
        // Enka 明确返回 UID 不存在
        UID_NOT_FOUND,
        // Enka 返回 UID 格式不合法
        INVALID_UID,
        // 用户侧展示柜关闭、没有角色、没有角色详情或资料不可用
        USER_SIDE,
        // Enka 请求失败、响应字段缺失或无法解析
        ENKA_FAILURE,
        // 本项目内部异常或实现缺陷
        INTERNAL_ERROR
    }
}
