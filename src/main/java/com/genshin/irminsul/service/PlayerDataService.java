package com.genshin.irminsul.service;

import com.genshin.irminsul.dto.account.AccountOverviewResponse;
import com.genshin.irminsul.dto.playerdata.CharacterListResponse;
import com.genshin.irminsul.dto.playerdata.CharacterPanelResponse;

/** 个人游戏数据业务 */
public interface PlayerDataService {

    /**
     * 手动刷新当前查看 UID 的 Enka 数据
     *
     * @param accountId 平台账号标识
     */
    void refreshCurrentUid(String accountId);

    /**
     * 查询账号总览
     *
     * @param accountId 平台账号标识
     * @return 账号摘要与当前查看 UID 的玩家信息
     */
    AccountOverviewResponse getOverview(String accountId);

    /**
     * 查询当前展示柜角色列表
     *
     * @param accountId 平台账号标识
     * @return 角色简要列表
     */
    CharacterListResponse getCharacters(String accountId);

    /**
     * 查询当前展示柜中指定角色的面板
     *
     * @param accountId 平台账号标识
     * @param avatarId  角色 ID
     * @return 角色面板
     */
    CharacterPanelResponse getCharacterPanel(String accountId, Integer avatarId);
}
