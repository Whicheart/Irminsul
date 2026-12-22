package com.genshin.irminsul.dto.enka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

/** 校验通过的 Enka 完整响应 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnkaResponse {

    // 完整原始响应文本
    private String rawJson;

    // 解析后的完整响应根节点
    private JsonNode root;

    // 数据源返回的 UID
    private String uid;

    // 数据源返回的原始 region
    private String region;

    // 数据源返回的 ttl 秒数
    private Long ttl;

    // 数据源是否标记玩家资料不可用
    private Boolean profileUnavailable;
}
