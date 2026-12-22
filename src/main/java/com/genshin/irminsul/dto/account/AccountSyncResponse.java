package com.genshin.irminsul.dto.account;

import lombok.Data;

/** 使用同步码建立设备会话的结果 */
@Data
public class AccountSyncResponse {

    // 新建立的设备会话令牌
    private String sessionToken;

    // 平台账号摘要
    private AccountResponse account;
}
