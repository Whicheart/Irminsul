package com.genshin.irminsul.service.impl;

import com.genshin.irminsul.dto.enka.EnkaResponse;
import com.genshin.irminsul.entity.playerdata.UidSnapshot;
import com.genshin.irminsul.repository.playerdata.UidSnapshotRepository;
import com.genshin.irminsul.service.ArtifactBackpackService;
import com.genshin.irminsul.service.PlayerDataSnapshotService;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

/** 个人游戏数据快照保存业务实现 */
@Service
@RequiredArgsConstructor
public class PlayerDataSnapshotServiceImpl implements PlayerDataSnapshotService {

    // UID 数据快照仓储
    private final UidSnapshotRepository uidSnapshotRepository;

    // 圣遗物背包业务
    private final ArtifactBackpackService artifactBackpackService;

    /**
     * 保存完整成功的 Enka 响应快照，并把已装备圣遗物导入对应 UID 的背包
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     * @param response  完整成功的 Enka 响应
     */
    @Override
    public void saveSuccessfulFetch(String accountId, Integer uid, EnkaResponse response) {
        UidSnapshot snapshot = uidSnapshotRepository
                .findByAccountIdAndUid(accountId, uid)
                .orElseGet(() -> {
                    UidSnapshot created = new UidSnapshot();
                    created.setId(UUID.randomUUID().toString());
                    created.setAccountId(accountId);
                    created.setUid(uid);
                    return created;
                });
        snapshot.setRawJson(response.getRawJson());
        snapshot.setRegion(response.getRegion());
        snapshot.setTtl(response.getTtl());
        snapshot.setNickname(extractNickname(response.getRoot()));
        snapshot.setFetchedAt(Instant.now());
        uidSnapshotRepository.save(snapshot);
        artifactBackpackService.importArtifacts(accountId, uid, response);
    }

    // 从完整响应中读取玩家昵称
    private static String extractNickname(JsonNode root) {
        if (root == null) {
            return null;
        }
        JsonNode playerInfo = root.get("playerInfo");
        if (playerInfo == null || !playerInfo.isObject()) {
            return null;
        }
        JsonNode nickname = playerInfo.get("nickname");
        return nickname != null && nickname.isTextual() ? nickname.asText() : null;
    }
}
