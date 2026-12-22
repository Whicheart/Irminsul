package com.genshin.irminsul.repository.account;

import com.genshin.irminsul.entity.account.Account;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import org.springframework.stereotype.Repository;

/** 平台账号仓储，对应 account 集合 */
@Repository
public interface AccountRepository extends MongoRepository<Account, String> {

    /**
     * 按同步码查询平台账号
     *
     * @param syncCode 同步码
     * @return 匹配的平台账号
     */
    Optional<Account> findBySyncCode(String syncCode);

    /**
     * 把 UID 追加到绑定列表末尾，仅在未绑定且绑定数量少于 5 时生效
     *
     * @param accountId 平台账号标识
     * @param uid       待绑定 UID
     * @return 实际更新数量
     */
    @Query("{ '_id': ?0, 'boundUids': { $ne: ?1 }, 'boundUids.4': { $exists: false } }")
    @Update("{ '$push': { 'boundUids': ?1 } }")
    long addBoundUidIfAbsent(String accountId, Integer uid);

    /**
     * 当前查看 UID 为空时，设置当前查看 UID
     *
     * @param accountId 平台账号标识
     * @param uid       要设置的 UID
     * @return 实际更新数量
     */
    @Query("{ '_id': ?0, 'currentUid': null }")
    @Update("{ '$set': { 'currentUid': ?1 } }")
    long initializeCurrentUidIfAbsent(String accountId, Integer uid);

    /**
     * UID 已绑定在账号内时设置当前查看 UID
     *
     * @param accountId 平台账号标识
     * @param uid       要切换到的 UID
     * @return 实际更新数量
     */
    @Query("{ '_id': ?0, 'boundUids': ?1 }")
    @Update("{ '$set': { 'currentUid': ?1 } }")
    long setCurrentUidIfBound(String accountId, Integer uid);

    /**
     * 当前查看 UID 仍为旧值时替换为新的 UID，用于解绑后的兜底切换
     *
     * @param accountId 平台账号标识
     * @param oldUid    旧当前查看 UID
     * @param newUid    新当前查看 UID，没有剩余 UID 时为 null
     * @return 实际更新数量
     */
    @Query("{ '_id': ?0, 'currentUid': ?1 }")
    @Update("{ '$set': { 'currentUid': ?2 } }")
    long replaceCurrentUidIfMatches(String accountId, Integer oldUid, Integer newUid);

    /**
     * 从绑定列表中移除 UID
     *
     * @param accountId 平台账号标识
     * @param uid       要移除的 UID
     * @return 实际更新数量
     */
    @Query("{ '_id': ?0, 'boundUids': ?1 }")
    @Update("{ '$pull': { 'boundUids': ?1 } }")
    long removeBoundUid(String accountId, Integer uid);

    /**
     * 更新同步码
     *
     * @param accountId 平台账号标识
     * @param syncCode  新同步码
     * @return 实际更新数量
     */
    @Query("{ '_id': ?0 }")
    @Update("{ '$set': { 'syncCode': ?1 } }")
    long updateSyncCode(String accountId, String syncCode);
}
