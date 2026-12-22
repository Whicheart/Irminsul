package com.genshin.irminsul.dto.playerdata;

import java.util.List;
import lombok.Data;

/** 当前查看 UID 的角色面板 */
@Data
public class CharacterPanelResponse {

    // 当前查看 UID
    private Integer currentUid;

    // 角色基础信息
    private Integer avatarId;
    private String name;
    private String iconName;
    private Integer level;
    private Integer constellationCount;
    private Integer friendshipLevel;

    // 战斗天赋
    private List<CombatTalent> combatTalents;

    // 固有天赋
    private List<PassiveTalent> passiveTalents;

    // 已解锁命座
    private List<PanelConstellation> constellations;

    // 武器
    private PanelWeapon weapon;

    // 已装备圣遗物
    private List<PanelArtifact> artifacts;

    // 面板属性
    private List<PanelAttribute> attributes;

    // 战斗天赋
    @Data
    public static class CombatTalent {

        // 技能 ID
        private Integer skillId;

        // 技能名称
        private String name;

        // 技能图标名
        private String iconName;

        // 当前等级
        private Integer level;
    }

    // 固有天赋
    @Data
    public static class PassiveTalent {

        // 固有天赋 ID
        private Integer proudSkillId;

        // 天赋名称
        private String name;

        // 天赋描述
        private String desc;

        // 天赋图标名
        private String iconName;
    }

    // 命座
    @Data
    public static class PanelConstellation {

        // 命座 ID
        private Integer talentId;

        // 命座名称
        private String name;

        // 命座描述
        private String desc;

        // 命座加强描述
        private String descExtra;

        // 命座图标名
        private String iconName;
    }

    // 武器
    @Data
    public static class PanelWeapon {

        // 武器 ID
        private Integer itemId;

        // 武器名称
        private String name;

        // 武器图标名
        private String iconName;

        // 稀有度
        private Integer rankLevel;

        // 武器等级
        private Integer level;

        // 突破等级
        private Integer promoteLevel;

        // 精炼等级，按 Enka affixMap 换算
        private Integer refinement;

        // 武器属性
        private List<PanelStat> stats;
    }

    // 圣遗物卡片
    @Data
    public static class PanelArtifact {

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
        private PanelStat mainStat;

        // 副词条
        private List<PanelStat> substats;
    }

    // 装备属性
    @Data
    public static class PanelStat {

        // 属性类型
        private String propType;

        // 中文属性名
        private String name;

        // 数据源返回的数值
        private Double value;
    }

    // 面板属性
    @Data
    public static class PanelAttribute {

        // Enka 属性 ID
        private Integer propId;

        // 中文属性名
        private String name;

        // 数据源返回的数值
        private Double value;
    }
}
