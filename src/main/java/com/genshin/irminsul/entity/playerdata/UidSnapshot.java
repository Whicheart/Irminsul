package com.genshin.irminsul.entity.playerdata;

import java.time.Instant;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** 账号下某个 UID 最近一次完整成功获取的数据快照 */
@Data
@Document(collection = "uid_snapshot")
@CompoundIndex(name = "uid_snapshot_account_uid_unique", def = "{'accountId': 1, 'uid': 1}", unique = true)
public class UidSnapshot {

    // 快照标识
    @Id
    private String id;

    // 所属平台账号标识
    @Field("accountId")
    private String accountId;

    // 绑定 UID
    @Field("uid")
    private Integer uid;

    // 完整保留的 Enka 原始响应
    @Field("rawJson")
    private String rawJson;

    // 数据源返回的原始 region
    @Field("region")
    private String region;

    // 数据源返回的 ttl 秒数
    @Field("ttl")
    private Long ttl;

    // 玩家昵称，用于账号显示标识
    @Field("nickname")
    private String nickname;

    // 最近一次完整成功获取的时间
    @Field("fetchedAt")
    private Instant fetchedAt;
}
