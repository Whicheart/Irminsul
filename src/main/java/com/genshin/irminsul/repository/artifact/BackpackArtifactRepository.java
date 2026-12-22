package com.genshin.irminsul.repository.artifact;

import com.genshin.irminsul.entity.artifact.BackpackArtifact;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/** 圣遗物背包仓储，对应 backpack_artifact 集合 */
@Repository
public interface BackpackArtifactRepository extends MongoRepository<BackpackArtifact, String> {

    /**
     * 查询账号下某个 UID 的全部背包圣遗物
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     * @return 背包条目列表
     */
    List<BackpackArtifact> findByAccountIdAndUid(String accountId, Integer uid);

    /**
     * 删除账号下某个 UID 的全部背包圣遗物
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     */
    void deleteByAccountIdAndUid(String accountId, Integer uid);

    /**
     * 删除账号下全部背包圣遗物
     *
     * @param accountId 平台账号标识
     */
    void deleteByAccountId(String accountId);
}
