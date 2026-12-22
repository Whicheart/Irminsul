package com.genshin.irminsul.service;

import com.genshin.irminsul.dto.enka.EnkaResponse;

/** 个人游戏数据快照保存业务 */
public interface PlayerDataSnapshotService {

    /**
     * 保存完整成功的 Enka 响应快照，并把已装备圣遗物导入对应 UID 的背包
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     * @param response  完整成功的 Enka 响应
     */
    void saveSuccessfulFetch(String accountId, Integer uid, EnkaResponse response);
}
