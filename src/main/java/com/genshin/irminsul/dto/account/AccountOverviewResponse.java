package com.genshin.irminsul.dto.account;

import lombok.Data;
import tools.jackson.databind.JsonNode;

/** 账号总览：绑定信息与当前查看 UID 的玩家信息 */
@Data
public class AccountOverviewResponse {

    // 平台账号摘要与绑定 UID 列表
    private AccountResponse account;

    // 数据源返回的原始 region，无快照时为 null
    private String region;

    // 数据源返回的完整玩家信息，无快照时为 null
    private JsonNode playerInfo;

    // 数据源是否标记玩家资料不可用，无快照时为 null
    private Boolean profileUnavailable;
}
