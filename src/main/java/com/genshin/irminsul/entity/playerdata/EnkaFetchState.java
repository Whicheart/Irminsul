package com.genshin.irminsul.entity.playerdata;

import java.time.Instant;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** 按 UID 统一维护的 Enka 获取状态 */
@Data
@Document(collection = "enka_fetch_state")
public class EnkaFetchState {

    // 状态记录标识
    @Id
    private String id;

    // 原神 UID，按 UID 统一计算获取频率
    @Field("uid")
    @Indexed(unique = true, name = "enka_fetch_state_uid_unique")
    private Integer uid;

    // 下一次允许向 Enka 发起获取的时间
    @Field("nextAllowedAt")
    private Instant nextAllowedAt;

    // 最近一次发起获取的时间
    @Field("lastAttemptAt")
    private Instant lastAttemptAt;

    // 最近一次成功响应中的 ttl，便于排查
    @Field("lastTtlSeconds")
    private Long lastTtlSeconds;
}
