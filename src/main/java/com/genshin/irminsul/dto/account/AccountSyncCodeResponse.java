package com.genshin.irminsul.dto.account;

import lombok.Data;

/** 平台账号同步码 */
@Data
public class AccountSyncCodeResponse {

    // 当前有效的同步码
    private String syncCode;
}
