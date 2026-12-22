package com.genshin.irminsul.repository.playerdata;

import com.genshin.irminsul.entity.playerdata.UidSnapshot;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/** UID 数据快照仓储，对应 uid_snapshot 集合 */
@Repository
public interface UidSnapshotRepository extends MongoRepository<UidSnapshot, String> {

    /**
     * 查询账号下某个 UID 的数据快照
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     * @return 匹配的数据快照
     */
    Optional<UidSnapshot> findByAccountIdAndUid(String accountId, Integer uid);

    /**
     * 查询账号下全部 UID 的数据快照
     *
     * @param accountId 平台账号标识
     * @return 数据快照列表
     */
    List<UidSnapshot> findByAccountId(String accountId);

    /**
     * 删除账号下某个 UID 的数据快照
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     */
    void deleteByAccountIdAndUid(String accountId, Integer uid);

    /**
     * 删除账号下全部 UID 的数据快照
     *
     * @param accountId 平台账号标识
     */
    void deleteByAccountId(String accountId);
}
