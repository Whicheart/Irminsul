package com.genshin.irminsul.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.genshin.irminsul.util.ArtifactScoringUtil.ArtifactData;
import com.genshin.irminsul.util.ArtifactScoringUtil.CharacterData;
import com.genshin.irminsul.util.ArtifactScoringUtil.ScoreRatio;
import com.genshin.irminsul.util.ArtifactScoringUtil.ScoreResult;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 圣遗物评分计算测试 */
class ArtifactScoringUtilTest {

    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL128;
    private static final String EQUIP_BRACER = "EQUIP_BRACER";
    private static final String EQUIP_NECKLACE = "EQUIP_NECKLACE";
    private static final String EQUIP_SHOES = "EQUIP_SHOES";
    private static final String EQUIP_RING = "EQUIP_RING";
    private static final String EQUIP_DRESS = "EQUIP_DRESS";
    private static final String HP_PERCENT = "FIGHT_PROP_HP_PERCENT";
    private static final String ATTACK_PERCENT = "FIGHT_PROP_ATTACK_PERCENT";
    private static final String DEFENSE_PERCENT = "FIGHT_PROP_DEFENSE_PERCENT";
    private static final String ELEMENT_MASTERY = "FIGHT_PROP_ELEMENT_MASTERY";
    private static final String CHARGE_EFFICIENCY = "FIGHT_PROP_CHARGE_EFFICIENCY";
    private static final String CRITICAL = "FIGHT_PROP_CRITICAL";
    private static final String CRITICAL_HURT = "FIGHT_PROP_CRITICAL_HURT";
    private static final String HEAL_ADD = "FIGHT_PROP_HEAL_ADD";
    private static final String ELEMENT_ADD_HURT = "FIGHT_PROP_ELEMENT_ADD_HURT";
    private static final String PHYSICAL_ADD_HURT = "FIGHT_PROP_PHYSICAL_ADD_HURT";
    private static final String FLAT_ATTACK = "FIGHT_PROP_ATTACK";
    private static final String FLAT_HP = "FIGHT_PROP_HP";
    private static final String FIRE_ADD_HURT = "FIGHT_PROP_FIRE_ADD_HURT";
    private static final String CRYO_ADD_HURT = "FIGHT_PROP_ICE_ADD_HURT";
    private static final String WIND_ADD_HURT = "FIGHT_PROP_WIND_ADD_HURT";
    private static final String WEAPON_POLE = "WEAPON_POLE";
    private static final String WEAPON_SWORD = "WEAPON_SWORD_ONE_HAND";
    private static final String WEAPON_BOW = "WEAPON_BOW";
    private static final String WEAPON_CATALYST = "WEAPON_CATALYST";

    private Map<String, ScoreRatio> scoreRatios;
    private Map<String, BigDecimal> maxMainStatValues;
    private Map<String, BigDecimal> maxSubstatValues;
    private CharacterData xiao;

    @BeforeEach
    void setUp() {
        scoreRatios = createScoreRatios();
        maxMainStatValues = createMaxMainStatValues();
        maxSubstatValues = createMaxSubstatValues();
        xiao = new CharacterData(
                new BigDecimal("11197"),
                new BigDecimal("349.2"),
                new BigDecimal("676"),
                WEAPON_POLE,
                WIND_ADD_HURT,
                xiaoWeights());
    }

    /**
     * 双暴评分只统计副词条中的暴击率与暴击伤害
     */
    @Test
    void calculatesCritScoreFromSubstatsOnly() {
        ArtifactData artifact = new ArtifactData(
                EQUIP_BRACER,
                FLAT_HP,
                new BigDecimal("4780"),
                Map.of(CRITICAL, new BigDecimal("3.89"), CRITICAL_HURT, new BigDecimal("7.77")));

        ScoreResult result = ArtifactScoringUtil.calculateScores(artifact, null, scoreRatios, null, null);

        assertDecimalEquals("15.6", result.getCritScore());
        assertNull(result.getCharacterScore());
    }

    /**
     * 双暴评分忽略主词条
     */
    @Test
    void dualCritScoreIgnoresMainStat() {
        ArtifactData artifact = new ArtifactData(
                EQUIP_DRESS, CRITICAL, new BigDecimal("31.1"), Map.of(CRITICAL_HURT, new BigDecimal("7.77")));

        ScoreResult result = ArtifactScoringUtil.calculateScores(artifact, null, scoreRatios, null, null);

        assertDecimalEquals("7.8", result.getCritScore());
    }

    /**
     * 最终结果按四舍五入保留一位小数
     */
    @Test
    void roundsCritScoreHalfUp() {
        ArtifactData artifact = new ArtifactData(
                EQUIP_BRACER, FLAT_HP, new BigDecimal("4780"), Map.of(CRITICAL, new BigDecimal("3.025")));

        ScoreResult result = ArtifactScoringUtil.calculateScores(artifact, null, scoreRatios, null, null);

        assertDecimalEquals("6.1", result.getCritScore());
    }

    /**
     * 文档示例：魈的 46.6% 攻击力主词条得分
     */
    @Test
    void calculatesMainStatExample() {
        ArtifactData artifact = new ArtifactData(EQUIP_SHOES, ATTACK_PERCENT, new BigDecimal("46.6"), Map.of());

        BigDecimal score = ArtifactScoringUtil.calculateMainStatScore(artifact, xiao, scoreRatios);

        assertDecimalEquals("11.6625", score);
    }

    /**
     * 花、羽的主词条不计分
     */
    @Test
    void flowerAndFeatherMainStatScoreIsZero() {
        ArtifactData flower = new ArtifactData(EQUIP_BRACER, FLAT_HP, new BigDecimal("4780"), Map.of());
        ArtifactData feather = new ArtifactData(EQUIP_NECKLACE, FLAT_ATTACK, new BigDecimal("311"), Map.of());

        assertDecimalEquals("0", ArtifactScoringUtil.calculateMainStatScore(flower, xiao, scoreRatios));
        assertDecimalEquals("0", ArtifactScoringUtil.calculateMainStatScore(feather, xiao, scoreRatios));
    }

    /**
     * 文档示例：魈的 11.7% 攻击力副词条得分
     */
    @Test
    void calculatesSubstatExample() {
        ArtifactData artifact = new ArtifactData(
                EQUIP_BRACER, FLAT_HP, new BigDecimal("4780"), Map.of(ATTACK_PERCENT, new BigDecimal("11.7")));

        BigDecimal actual = ArtifactScoringUtil.calculateSubstatScore(artifact, xiao, scoreRatios);
        BigDecimal expected = new BigDecimal("11.7")
                .multiply(new BigDecimal("622"))
                .multiply(new BigDecimal("75"))
                .divide(new BigDecimal("466").multiply(new BigDecimal("100")), MATH_CONTEXT);

        assertDecimalEquals(expected.toPlainString(), actual);
        assertDecimalEquals("11.71255365", actual.setScale(8, RoundingMode.HALF_UP));
    }

    /**
     * 小攻击副词条先按角色 90 级基础攻击折算为大攻击
     */
    @Test
    void convertsFlatAttackSubstat() {
        ArtifactData artifact = new ArtifactData(
                EQUIP_BRACER, FLAT_HP, new BigDecimal("4780"), Map.of(FLAT_ATTACK, new BigDecimal("50")));
        BigDecimal attackBase = new BigDecimal("349.2");
        BigDecimal equivalentAttackPercent = new BigDecimal("50")
                .divide(attackBase.add(new BigDecimal("608.074")), MATH_CONTEXT)
                .multiply(new BigDecimal("100"), MATH_CONTEXT);
        BigDecimal expected = equivalentAttackPercent
                .multiply(new BigDecimal("622"))
                .multiply(new BigDecimal("75"))
                .divide(new BigDecimal("466").multiply(new BigDecimal("100")), MATH_CONTEXT);

        BigDecimal actual = ArtifactScoringUtil.calculateSubstatScore(artifact, xiao, scoreRatios);

        assertDecimalEquals("5.223164945", equivalentAttackPercent.setScale(9, RoundingMode.HALF_UP));
        assertDecimalEquals(expected.toPlainString(), actual);
    }

    /**
     * 理论最高分排除已作为主词条的词条，并按 6+1+1+1 分配副词条强化次数
     */
    @Test
    void calculatesTheoreticalMaxWithMainSubstatExclusion() {
        Map<String, Integer> weights = weights(
                ATTACK_PERCENT, 100,
                CRITICAL, 50,
                CRITICAL_HURT, 50);
        CharacterData character = new CharacterData(
                new BigDecimal("10000"),
                new BigDecimal("300"),
                new BigDecimal("600"),
                WEAPON_POLE,
                WIND_ADD_HURT,
                weights);
        ArtifactData artifact = new ArtifactData(EQUIP_DRESS, ATTACK_PERCENT, new BigDecimal("46.6"), Map.of());

        BigDecimal theoreticalMax = ArtifactScoringUtil.calculateTheoreticalMaxScore(
                artifact, character, scoreRatios, maxMainStatValues, maxSubstatValues);

        // 主词条 46.6 × (622 / 466) / 4 = 15.55
        // 副词条：暴击率 6 次、暴击伤害 1 次；已作为主词条攻击力百分比被排除
        // 6 × 3.89 × 2 × 50% + 7.77 × 50% = 23.34 + 3.885 = 27.225
        assertDecimalEquals("42.775", theoreticalMax);
    }

    /**
     * 满权重主词条在无有效副词条时经全局修正后得到目标满分
     */
    @Test
    void fullWeightMainStatScoresTargetScore() {
        CharacterData character = new CharacterData(
                new BigDecimal("10000"),
                new BigDecimal("300"),
                new BigDecimal("600"),
                WEAPON_POLE,
                WIND_ADD_HURT,
                weights(ATTACK_PERCENT, 100));
        ArtifactData artifact = new ArtifactData(EQUIP_SHOES, ATTACK_PERCENT, new BigDecimal("46.6"), Map.of());

        ScoreResult result = ArtifactScoringUtil.calculateScores(
                artifact, character, scoreRatios, maxMainStatValues, maxSubstatValues);

        assertDecimalEquals("0", result.getCritScore());
        assertDecimalEquals("66.0", result.getCharacterScore());
    }

    /**
     * 花、羽与充能效率主词条的主词条适配系数固定为 1
     */
    @Test
    void adaptationCoefficientSpecialCases() {
        ArtifactData flower = new ArtifactData(EQUIP_BRACER, FLAT_HP, new BigDecimal("4780"), Map.of());
        ArtifactData energyRechargeSands =
                new ArtifactData(EQUIP_SHOES, CHARGE_EFFICIENCY, new BigDecimal("51.8"), Map.of());

        assertDecimalEquals("1", ArtifactScoringUtil.calculateAdaptationCoefficient(flower, xiao));
        assertDecimalEquals("1", ArtifactScoringUtil.calculateAdaptationCoefficient(energyRechargeSands, xiao));
    }

    /**
     * 非弓、法器角色的异元素火、水、冰、物伤杯按角色自身元素权重的 75% 计算
     */
    @Test
    void adaptationCoefficientCustomOffElementCupRule() {
        Map<String, Integer> weights = weights(
                ELEMENT_ADD_HURT, 100,
                PHYSICAL_ADD_HURT, 50);
        CharacterData swordCharacter = new CharacterData(
                new BigDecimal("10000"),
                new BigDecimal("300"),
                new BigDecimal("600"),
                WEAPON_SWORD,
                CRYO_ADD_HURT,
                weights);

        ArtifactData offElementCup = new ArtifactData(EQUIP_RING, FIRE_ADD_HURT, new BigDecimal("46.6"), Map.of());
        ArtifactData sameElementCup = new ArtifactData(EQUIP_RING, CRYO_ADD_HURT, new BigDecimal("46.6"), Map.of());
        ArtifactData physicalCup = new ArtifactData(EQUIP_RING, PHYSICAL_ADD_HURT, new BigDecimal("58.3"), Map.of());

        assertDecimalEquals("0.875", ArtifactScoringUtil.calculateAdaptationCoefficient(offElementCup, swordCharacter));
        assertDecimalEquals("1", ArtifactScoringUtil.calculateAdaptationCoefficient(sameElementCup, swordCharacter));
        assertDecimalEquals("0.875", ArtifactScoringUtil.calculateAdaptationCoefficient(physicalCup, swordCharacter));

        for (String weaponType : new String[] {WEAPON_BOW, WEAPON_CATALYST}) {
            CharacterData rangedCharacter = new CharacterData(
                    new BigDecimal("10000"),
                    new BigDecimal("300"),
                    new BigDecimal("600"),
                    weaponType,
                    CRYO_ADD_HURT,
                    weights);
            assertDecimalEquals(
                    "0.5", ArtifactScoringUtil.calculateAdaptationCoefficient(offElementCup, rangedCharacter));
        }
    }

    /**
     * 未配置角色权重时无法计算角色评分，双暴评分仍正常返回
     */
    @Test
    void skipsCharacterScoreWithoutWeights() {
        CharacterData noWeights = new CharacterData(
                new BigDecimal("10000"),
                new BigDecimal("300"),
                new BigDecimal("600"),
                WEAPON_POLE,
                WIND_ADD_HURT,
                Map.of());
        ArtifactData artifact = new ArtifactData(
                EQUIP_BRACER, FLAT_HP, new BigDecimal("4780"), Map.of(CRITICAL, new BigDecimal("3.89")));

        ScoreResult result = ArtifactScoringUtil.calculateScores(
                artifact, noWeights, scoreRatios, maxMainStatValues, maxSubstatValues);

        assertNotNull(result.getCritScore());
        assertDecimalEquals("7.8", result.getCritScore());
        assertNull(result.getCharacterScore());
    }

    private static void assertDecimalEquals(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(
                0,
                actual.compareTo(new BigDecimal(expected)),
                () -> "期望 " + expected + "，实际 " + actual.toPlainString());
    }

    private static Map<String, ScoreRatio> createScoreRatios() {
        Map<String, ScoreRatio> ratios = new HashMap<>();
        ratios.put(HP_PERCENT, ratio("622", "466"));
        ratios.put(ATTACK_PERCENT, ratio("622", "466"));
        ratios.put(DEFENSE_PERCENT, ratio("622", "583"));
        ratios.put(ELEMENT_MASTERY, ratio("622", "1865"));
        ratios.put(CHARGE_EFFICIENCY, ratio("622", "518"));
        ratios.put(CRITICAL, ratio("2", "1"));
        ratios.put(CRITICAL_HURT, ratio("1", "1"));
        ratios.put(HEAL_ADD, ratio("622", "359"));
        ratios.put(ELEMENT_ADD_HURT, ratio("622", "466"));
        ratios.put(PHYSICAL_ADD_HURT, ratio("622", "583"));
        return ratios;
    }

    private static Map<String, BigDecimal> createMaxMainStatValues() {
        Map<String, BigDecimal> values = new HashMap<>();
        values.put(HP_PERCENT, new BigDecimal("46.6"));
        values.put(ATTACK_PERCENT, new BigDecimal("46.6"));
        values.put(DEFENSE_PERCENT, new BigDecimal("58.3"));
        values.put(ELEMENT_MASTERY, new BigDecimal("186.5"));
        values.put(CHARGE_EFFICIENCY, new BigDecimal("51.8"));
        values.put(CRITICAL, new BigDecimal("31.1"));
        values.put(CRITICAL_HURT, new BigDecimal("62.2"));
        values.put(HEAL_ADD, new BigDecimal("35.9"));
        values.put(ELEMENT_ADD_HURT, new BigDecimal("46.6"));
        values.put(PHYSICAL_ADD_HURT, new BigDecimal("58.3"));
        return values;
    }

    private static Map<String, BigDecimal> createMaxSubstatValues() {
        Map<String, BigDecimal> values = new HashMap<>();
        values.put(HP_PERCENT, new BigDecimal("5.83"));
        values.put(ATTACK_PERCENT, new BigDecimal("5.83"));
        values.put(DEFENSE_PERCENT, new BigDecimal("7.29"));
        values.put(ELEMENT_MASTERY, new BigDecimal("23.31"));
        values.put(CHARGE_EFFICIENCY, new BigDecimal("6.48"));
        values.put(CRITICAL, new BigDecimal("3.89"));
        values.put(CRITICAL_HURT, new BigDecimal("7.77"));
        return values;
    }

    private static Map<String, Integer> xiaoWeights() {
        Map<String, Integer> weights = new HashMap<>();
        weights.put(HP_PERCENT, 0);
        weights.put(ATTACK_PERCENT, 75);
        weights.put(DEFENSE_PERCENT, 0);
        weights.put(CRITICAL, 100);
        weights.put(CRITICAL_HURT, 100);
        weights.put(ELEMENT_MASTERY, 0);
        weights.put(ELEMENT_ADD_HURT, 100);
        weights.put(PHYSICAL_ADD_HURT, 0);
        weights.put(CHARGE_EFFICIENCY, 55);
        weights.put(HEAL_ADD, 0);
        return weights;
    }

    private static Map<String, Integer> weights(Object... entries) {
        Map<String, Integer> weights = new HashMap<>();
        for (int i = 0; i < entries.length; i += 2) {
            weights.put((String) entries[i], (Integer) entries[i + 1]);
        }
        return weights;
    }

    private static ScoreRatio ratio(String numerator, String denominator) {
        return new ScoreRatio(new BigDecimal(numerator), new BigDecimal(denominator));
    }
}
