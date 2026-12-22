package com.genshin.irminsul.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 属性名称转换测试 */
class FightPropUtilTest {

    /**
     * Enka 数字属性 ID 应转换为中文属性名
     */
    @Test
    void translatesFightPropId() {
        assertEquals("生命值上限", FightPropUtil.translateFightPropId(2000));
        assertEquals("暴击率", FightPropUtil.translateFightPropId(20));
        assertEquals("暴击伤害", FightPropUtil.translateFightPropId(22));
        assertEquals("冰元素伤害加成", FightPropUtil.translateFightPropId(46));
        assertNull(FightPropUtil.translateFightPropId(9999));
    }

    /**
     * 装备属性中的固定数值属性应转换为中文属性名
     */
    @Test
    void translatesFlatEquipmentStats() {
        assertEquals("基础攻击力", FightPropUtil.translateStat("FIGHT_PROP_BASE_ATTACK"));
        assertEquals("生命值", FightPropUtil.translateStat("FIGHT_PROP_HP"));
        assertEquals("攻击力", FightPropUtil.translateStat("FIGHT_PROP_ATTACK"));
        assertEquals("防御力", FightPropUtil.translateStat("FIGHT_PROP_DEFENSE"));
    }
}
