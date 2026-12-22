package com.genshin.irminsul.entity.artifact;

import java.util.List;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** 账号下某个 UID 的圣遗物背包条目 */
@Data
@Document(collection = "backpack_artifact")
@CompoundIndex(
        name = "backpack_artifact_identity_unique",
        def = "{'accountId': 1, 'uid': 1, 'identityKey': 1}",
        unique = true)
public class BackpackArtifact {

    // 背包条目标识
    @Id
    private String id;

    // 所属平台账号标识
    @Field("accountId")
    private String accountId;

    // 所属绑定 UID
    @Field("uid")
    private Integer uid;

    // 用于判定同账号同 UID 内是否为同一件圣遗物的规范化标识
    @Field("identityKey")
    private String identityKey;

    // 套装 ID
    @Field("setId")
    private Integer setId;

    // 套装名称文本哈希
    @Field("setNameTextMapHash")
    private String setNameTextMapHash;

    // 圣遗物具体部位名称文本哈希
    @Field("pieceNameTextMapHash")
    private String pieceNameTextMapHash;

    // 图标名
    @Field("iconName")
    private String iconName;

    // 部位类型
    @Field("equipType")
    private String equipType;

    // 稀有度
    @Field("rankLevel")
    private Integer rankLevel;

    // 游戏内显示的等级（Enka 原始等级减一）
    @Field("level")
    private Integer level;

    // 主词条类型
    @Field("mainPropId")
    private String mainPropId;

    // 主词条数值
    @Field("mainPropValue")
    private Double mainPropValue;

    // 按原始顺序保存的副词条
    @Field("substats")
    private List<SubStat> substats;

    // 完整保留的数据源装备原始对象
    @Field("rawJson")
    private String rawJson;

    // 副词条
    @Data
    public static class SubStat {

        // 属性类型
        @Field("propType")
        private String propType;

        // 属性数值
        @Field("value")
        private Double value;
    }
}
