package com.genshin.irminsul.dto.account;

import lombok.Data;

/** 绑定 UID 结果 */
@Data
public class AccountBindResponse {

    // 首次绑定创建的设备会话令牌，已有账号新增绑定时为 null
    private String sessionToken;

    // 绑定后的平台账号摘要
    private AccountResponse account;

    // 绑定自动获取失败的提示文案，获取成功时为 null
    private String fetchMessage;
}
