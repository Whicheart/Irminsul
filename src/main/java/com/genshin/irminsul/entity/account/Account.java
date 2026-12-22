package com.genshin.irminsul.entity.account;

import java.time.Instant;
import java.util.List;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** 平台账号 */
@Data
@Document(collection = "account")
public class Account {

    // 平台账号标识
    @Id
    private String id;

    // 同步码，可查看、可重新生成
    @Field("syncCode")
    @Indexed(unique = true, name = "account_sync_code_unique")
    private String syncCode;

    // 当前查看 UID，没有可查看 UID 时为空
    @Field("currentUid")
    private Integer currentUid;

    // 按绑定先后保存的 UID 列表，首个为默认 UID
    @Field("boundUids")
    private List<Integer> boundUids;

    // 账号创建时间
    @Field("createdAt")
    private Instant createdAt;
}
