package com.genshin.irminsul.dto.account;

import lombok.Data;

/** 使用同步码加入平台账号请求 */
@Data
public class AccountSyncRequest {

    // 平台账号同步码
    private String syncCode;
}
