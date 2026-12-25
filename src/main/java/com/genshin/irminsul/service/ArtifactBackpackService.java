package com.genshin.irminsul.service;

import com.genshin.irminsul.dto.artifact.BackpackArtifactListResponse;
import com.genshin.irminsul.dto.enka.EnkaResponse;
import java.util.List;

/** 圣遗物背包业务 */
public interface ArtifactBackpackService {

    /**
     * 查询指定 UID 的圣遗物背包列表
     *
     * @param accountId  平台账号标识
     * @param uid        9 位原神 UID 文本
     * @param setIds     套装 ID 筛选，可选
     * @param ranks      稀有度筛选，可选
     * @param equipTypes 部位类型筛选，可选
     * @return 筛选后的圣遗物卡片与全部圣遗物的套装件数
     */
    BackpackArtifactListResponse getArtifacts(
            String accountId, String uid, List<Integer> setIds, List<Integer> ranks, List<String> equipTypes);

    /**
     * 从指定 UID 的背包中删除一件圣遗物
     *
     * @param accountId  平台账号标识
     * @param uid        9 位原神 UID 文本
     * @param artifactId 背包条目标识
     */
    void deleteArtifact(String accountId, String uid, String artifactId);

    /**
     * 把一次完整成功的 Enka 响应中的已装备圣遗物加入指定 UID 的背包
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     * @param response  完整成功的 Enka 响应
     */
    void importArtifacts(String accountId, Integer uid, EnkaResponse response);

    /**
     * 删除账号下指定 UID 的全部背包圣遗物
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     */
    void deleteByUid(String accountId, Integer uid);

    /**
     * 删除账号下全部背包圣遗物
     *
     * @param accountId 平台账号标识
     */
    void deleteByAccount(String accountId);
}
