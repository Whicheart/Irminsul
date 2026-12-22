package com.genshin.irminsul.dto.account;

import lombok.Data;

/** 绑定 UID 请求 */
@Data
public class AccountBindRequest {

    // 9 位原神 UID
    private String uid;
}
