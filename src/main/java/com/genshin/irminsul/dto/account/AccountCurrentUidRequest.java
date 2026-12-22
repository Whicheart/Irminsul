package com.genshin.irminsul.dto.account;

import lombok.Data;

/** 切换当前查看 UID 请求 */
@Data
public class AccountCurrentUidRequest {

    // 平台账号已绑定的 9 位原神 UID
    private String uid;
}
