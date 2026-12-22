package com.genshin.irminsul.repository.playerdata;

import com.genshin.irminsul.entity.playerdata.EnkaFetchState;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import org.springframework.stereotype.Repository;

/** Enka 获取状态仓储，对应 enka_fetch_state 集合 */
@Repository
public interface EnkaFetchStateRepository extends MongoRepository<EnkaFetchState, String> {

    /**
     * 按 UID 查询获取状态
     *
     * @param uid UID
     * @return 获取状态
     */
    Optional<EnkaFetchState> findByUid(Integer uid);

    /**
     * 已到允许获取时间时占用本次获取资格
     *
     * @param uid            UID
     * @param now            当前时间
     * @param lastAttemptAt  本次尝试时间
     * @param nextAllowedAt  本次占用后下一次允许获取的时间
     * @return 实际更新数量
     */
    @Query("{ 'uid': ?0, 'nextAllowedAt': { $lte: ?1 } }")
    @Update("{ '$set': { 'lastAttemptAt': ?2, 'nextAllowedAt': ?3 } }")
    long reserveIfDue(Integer uid, Instant now, Instant lastAttemptAt, Instant nextAllowedAt);
}
