package com.genshin.irminsul.repository.account;

import com.genshin.irminsul.entity.account.AccountSession;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/** 平台账号会话仓储，对应 account_session 集合 */
@Repository
public interface AccountSessionRepository extends MongoRepository<AccountSession, String> {

    /**
     * 按令牌哈希查询设备会话
     *
     * @param tokenHash 令牌哈希
     * @return 匹配的设备会话
     */
    Optional<AccountSession> findByTokenHash(String tokenHash);

    /**
     * 删除账号下的全部设备会话
     *
     * @param accountId 平台账号标识
     */
    void deleteByAccountId(String accountId);
}
