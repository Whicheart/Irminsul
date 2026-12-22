package com.genshin.irminsul.entity.account;

import java.time.Instant;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** 平台账号的设备会话 */
@Data
@Document(collection = "account_session")
public class AccountSession {

    // 会话记录标识
    @Id
    private String id;

    // 设备会话令牌哈希，不保存明文令牌
    @Field("tokenHash")
    @Indexed(unique = true, name = "account_session_token_hash_unique")
    private String tokenHash;

    // 所属平台账号标识
    @Field("accountId")
    @Indexed(name = "account_session_account_id")
    private String accountId;

    // 会话创建时间
    @Field("createdAt")
    private Instant createdAt;
}
