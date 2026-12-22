package com.genshin.irminsul.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.genshin.irminsul.entity.artifact.BackpackArtifact;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 圣遗物背包去重标识测试 */
class ArtifactIdentityTest {

    // 构造副词条
    private static BackpackArtifact.SubStat substat(String propType, double value) {
        BackpackArtifact.SubStat substat = new BackpackArtifact.SubStat();
        substat.setPropType(propType);
        substat.setValue(value);
        return substat;
    }

    // 构造去重标识
    private static String identity(double mainValue, List<BackpackArtifact.SubStat> substats) {
        return ArtifactBackpackServiceImpl.buildIdentityKey(
                15020, "piece-hash", 5, 20, "FIGHT_PROP_HP", mainValue, substats);
    }

    /**
     * 内容相同的圣遗物生成相同的去重标识
     */
    @Test
    void identicalArtifactsShareIdentity() {
        List<BackpackArtifact.SubStat> substats = List.of(
                substat("FIGHT_PROP_HP_PERCENT", 5.8),
                substat("FIGHT_PROP_CRITICAL", 3.9),
                substat("FIGHT_PROP_CRITICAL_HURT", 7.8),
                substat("FIGHT_PROP_DEFENSE", 23.0));
        assertEquals(identity(4780.0, substats), identity(4780.0, substats));
    }

    /**
     * 副词条顺序不同视为不同圣遗物
     */
    @Test
    void substatOrderChangesIdentity() {
        BackpackArtifact.SubStat first = substat("FIGHT_PROP_HP_PERCENT", 5.8);
        BackpackArtifact.SubStat second = substat("FIGHT_PROP_CRITICAL", 3.9);
        assertNotEquals(identity(4780.0, List.of(first, second)), identity(4780.0, List.of(second, first)));
    }

    /**
     * 属性数值差异会改变去重标识
     */
    @Test
    void statValueChangesIdentity() {
        BackpackArtifact.SubStat substat = substat("FIGHT_PROP_CRITICAL", 3.9);
        assertNotEquals(identity(4780.0, List.of(substat)), identity(4781.0, List.of(substat)));
    }

    /**
     * 数值文本应去除无意义的尾随零
     */
    @Test
    void numberFormattingIsNormalized() {
        assertEquals("4780", ArtifactBackpackServiceImpl.formatNumber(4780.0));
        assertEquals("22.1", ArtifactBackpackServiceImpl.formatNumber(22.1));
        assertEquals("0", ArtifactBackpackServiceImpl.formatNumber(0.0));
    }
}
