package com.genshin.irminsul.dto.account;

import java.util.List;
import lombok.Data;

/** 平台账号摘要 */
@Data
public class AccountResponse {

    // 平台账号标识
    private String accountId;

    // 默认 UID，无绑定 UID 时为 null
    private Integer defaultUid;

    // 默认 UID 对应快照中的昵称，无可用昵称时为 null
    private String defaultUidNickname;

    // 当前查看 UID，无绑定 UID 时为 null
    private Integer currentUid;

    // 按绑定先后排列的 UID 列表
    private List<BoundUid> boundUids;

    // 已绑定 UID 摘要
    @Data
    public static class BoundUid {

        // UID
        private Integer uid;

        // 该 UID 快照中的昵称，无可用快照时为 null
        private String nickname;

        // 是否为默认 UID
        private Boolean isDefault;

        // 是否为当前查看 UID
        private Boolean isCurrent;
    }
}
