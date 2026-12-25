package com.genshin.irminsul.service;

import com.genshin.irminsul.dto.account.AccountOverviewResponse;
import com.genshin.irminsul.dto.playerdata.CharacterListResponse;
import com.genshin.irminsul.dto.playerdata.CharacterPanelResponse;

/** 个人游戏数据业务 */
public interface PlayerDataService {

    /**
     * 手动刷新指定 UID 的 Enka 数据
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     */
    void refreshUid(String accountId, String uid);

    /**
     * 查询指定 UID 的总览
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 账号摘要与指定 UID 的玩家信息
     */
    AccountOverviewResponse getOverview(String accountId, String uid);

    /**
     * 查询指定 UID 的展示柜角色列表
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 角色简要列表
     */
    CharacterListResponse getCharacters(String accountId, String uid);

    /**
     * 查询指定 UID 的展示柜中指定角色的面板
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @param avatarId  角色 ID
     * @return 角色面板
     */
    CharacterPanelResponse getCharacterPanel(String accountId, String uid, Integer avatarId);
}
