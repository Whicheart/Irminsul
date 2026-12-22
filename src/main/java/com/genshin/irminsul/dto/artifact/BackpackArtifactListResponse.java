package com.genshin.irminsul.dto.artifact;

import java.util.List;
import lombok.Data;

/** 当前查看 UID 的圣遗物背包列表 */
@Data
public class BackpackArtifactListResponse {

    // 按筛选与固定排序后的圣遗物卡片
    private List<BackpackArtifactItem> artifacts;

    // 背包内全部圣遗物的套装件数
    private List<ArtifactSetCount> setCounts;

    // 圣遗物卡片
    @Data
    public static class BackpackArtifactItem {

        // 背包条目标识
        private String id;

        // 套装 ID
        private Integer setId;

        // 套装名称
        private String setName;

        // 部位类型
        private String equipType;

        // 圣遗物具体名称
        private String pieceName;

        // 图标名
        private String iconName;

        // 稀有度
        private Integer rankLevel;

        // 游戏内显示等级
        private Integer level;

        // 主词条
        private BackpackStat mainStat;

        // 副词条
        private List<BackpackStat> substats;
    }

    // 装备属性
    @Data
    public static class BackpackStat {

        // 属性类型
        private String propType;

        // 中文属性名
        private String name;

        // 数据源返回的数值
        private Double value;
    }

    // 套装件数
    @Data
    public static class ArtifactSetCount {

        // 套装 ID
        private Integer setId;

        // 套装名称
        private String setName;

        // 件数
        private Integer count;
    }
}
