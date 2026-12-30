package com.genshin.irminsul.util;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;

/**
 * 圣遗物评分计算工具
 *
 * <p>只负责纯计算，角色数据、配置数据和圣遗物最大档位数据均由调用方传入
 */
public final class ArtifactScoringUtil {

    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL128;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal FOUR = new BigDecimal("4");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TARGET_SCORE = new BigDecimal("66");
    private static final BigDecimal WEAPON_BASE_ATTACK = new BigDecimal("608.074");
    private static final BigDecimal ELEMENT_CUP_WEIGHT_FACTOR = new BigDecimal("0.75");
    private static final BigDecimal FIRST_SUBSTAT_ROLL_COUNT = new BigDecimal("6");
    private static final BigDecimal OTHER_SUBSTAT_ROLL_COUNT = BigDecimal.ONE;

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

    private static final String FLAT_HP = "FIGHT_PROP_HP";
    private static final String FLAT_ATTACK = "FIGHT_PROP_ATTACK";
    private static final String FLAT_DEFENSE = "FIGHT_PROP_DEFENSE";

    private static final String FIRE_ADD_HURT = "FIGHT_PROP_FIRE_ADD_HURT";
    private static final String WATER_ADD_HURT = "FIGHT_PROP_WATER_ADD_HURT";
    private static final String ICE_ADD_HURT = "FIGHT_PROP_ICE_ADD_HURT";
    private static final String ELEC_ADD_HURT = "FIGHT_PROP_ELEC_ADD_HURT";
    private static final String WIND_ADD_HURT = "FIGHT_PROP_WIND_ADD_HURT";
    private static final String ROCK_ADD_HURT = "FIGHT_PROP_ROCK_ADD_HURT";
    private static final String GRASS_ADD_HURT = "FIGHT_PROP_GRASS_ADD_HURT";

    private static final String WEAPON_BOW = "WEAPON_BOW";
    private static final String WEAPON_CATALYST = "WEAPON_CATALYST";

    private static final List<String> SUBSTAT_SCORE_KEYS = List.of(
            HP_PERCENT, ATTACK_PERCENT, DEFENSE_PERCENT, ELEMENT_MASTERY, CHARGE_EFFICIENCY, CRITICAL, CRITICAL_HURT);
    private static final List<String> SANDS_MAIN_SCORE_KEYS =
            List.of(HP_PERCENT, ATTACK_PERCENT, DEFENSE_PERCENT, ELEMENT_MASTERY, CHARGE_EFFICIENCY);
    private static final List<String> GOBLET_MAIN_SCORE_KEYS =
            List.of(HP_PERCENT, ATTACK_PERCENT, DEFENSE_PERCENT, ELEMENT_MASTERY, ELEMENT_ADD_HURT, PHYSICAL_ADD_HURT);
    private static final List<String> CIRCLET_MAIN_SCORE_KEYS =
            List.of(HP_PERCENT, ATTACK_PERCENT, DEFENSE_PERCENT, ELEMENT_MASTERY, CRITICAL, CRITICAL_HURT, HEAL_ADD);
    private static final Set<String> ELEMENT_DAMAGE_PROP_TYPES = Set.of(
            FIRE_ADD_HURT, WATER_ADD_HURT, ICE_ADD_HURT, ELEC_ADD_HURT, WIND_ADD_HURT, ROCK_ADD_HURT, GRASS_ADD_HURT);
    private static final Set<String> CUSTOM_OFF_ELEMENT_CUP_PROP_TYPES =
            Set.of(FIRE_ADD_HURT, WATER_ADD_HURT, ICE_ADD_HURT, PHYSICAL_ADD_HURT);

    private ArtifactScoringUtil() {}

    /**
     * 计算单件圣遗物的双暴评分与角色评分
     *
     * @param artifact           圣遗物数据
     * @param character          角色数据；为空时只计算双暴评分
     * @param scoreRatios        词条评分系数，按 FIGHT_PROP_* 词条类型索引
     * @param maxMainStatValues  五星圣遗物主词条满级值，按评分词条类型索引
     * @param maxSubstatValues   五星圣遗物副词条最大档值，按评分词条类型索引
     * @return 评分结果；角色评分无法计算时为 null
     */
    public static ScoreResult calculateScores(
            ArtifactData artifact,
            CharacterData character,
            Map<String, ScoreRatio> scoreRatios,
            Map<String, BigDecimal> maxMainStatValues,
            Map<String, BigDecimal> maxSubstatValues) {
        Objects.requireNonNull(artifact, "artifact");
        Objects.requireNonNull(scoreRatios, "scoreRatios");

        BigDecimal critScore = roundFinal(calculateCritScore(artifact));
        BigDecimal characterScore = null;
        if (character != null && hasWeights(character)) {
            Objects.requireNonNull(maxMainStatValues, "maxMainStatValues");
            Objects.requireNonNull(maxSubstatValues, "maxSubstatValues");
            BigDecimal rawCharacterScore =
                    calculateCharacterScore(artifact, character, scoreRatios, maxMainStatValues, maxSubstatValues);
            if (rawCharacterScore != null) {
                characterScore = roundFinal(rawCharacterScore);
            }
        }
        return new ScoreResult(critScore, characterScore);
    }

    // 双暴评分：只看副词条中的暴击率与暴击伤害
    static BigDecimal calculateCritScore(ArtifactData artifact) {
        BigDecimal score = ZERO;
        for (Map.Entry<String, BigDecimal> entry : artifact.getSubstats().entrySet()) {
            BigDecimal value = nullToZero(entry.getValue());
            if (CRITICAL.equals(entry.getKey())) {
                score = score.add(value.multiply(TWO));
            } else if (CRITICAL_HURT.equals(entry.getKey())) {
                score = score.add(value);
            }
        }
        return score;
    }

    // 主词条评分：花、羽不计主词条，沙、杯、头按正常词条分数再除以 4
    static BigDecimal calculateMainStatScore(
            ArtifactData artifact, CharacterData character, Map<String, ScoreRatio> scoreRatios) {
        if (isFlowerOrFeather(artifact.getEquipType())) {
            return ZERO;
        }
        String mainPropType = artifact.getMainStatPropType();
        if (mainPropType == null) {
            return ZERO;
        }
        int weight = mainStatScoreWeight(mainPropType, character);
        if (weight <= 0) {
            return ZERO;
        }
        String scoreKey = mainStatScoreKey(mainPropType);
        BigDecimal statScore =
                calculateStatScore(scoreKey, nullToZero(artifact.getMainStatValue()), weight, scoreRatios);
        return statScore.divide(FOUR, MATH_CONTEXT);
    }

    // 副词条评分：小词条先按角色 90 级基础属性折算成等效大词条
    static BigDecimal calculateSubstatScore(
            ArtifactData artifact, CharacterData character, Map<String, ScoreRatio> scoreRatios) {
        BigDecimal total = ZERO;
        for (Map.Entry<String, BigDecimal> entry : artifact.getSubstats().entrySet()) {
            String propType = entry.getKey();
            BigDecimal value = nullToZero(entry.getValue());
            if (value.signum() == 0) {
                continue;
            }
            String scoreKey = propType;
            BigDecimal effectiveValue = value;
            if (FLAT_HP.equals(propType)) {
                scoreKey = HP_PERCENT;
                effectiveValue = convertFlatStat(value, character.getBaseHp());
            } else if (FLAT_ATTACK.equals(propType)) {
                scoreKey = ATTACK_PERCENT;
                effectiveValue =
                        convertFlatStat(value, character.getBaseAttack().add(WEAPON_BASE_ATTACK));
            } else if (FLAT_DEFENSE.equals(propType)) {
                scoreKey = DEFENSE_PERCENT;
                effectiveValue = convertFlatStat(value, character.getBaseDefense());
            }
            int weight = weightOf(character.getWeights(), scoreKey);
            if (weight <= 0) {
                continue;
            }
            total = total.add(calculateStatScore(scoreKey, effectiveValue, weight, scoreRatios));
        }
        return total;
    }

    // 全局修正系数使用的理论最高分：最优主词条 + 最高档副词条的最优强化分布
    static BigDecimal calculateTheoreticalMaxScore(
            ArtifactData artifact,
            CharacterData character,
            Map<String, ScoreRatio> scoreRatios,
            Map<String, BigDecimal> maxMainStatValues,
            Map<String, BigDecimal> maxSubstatValues) {
        String bestMainKey = bestMainKey(artifact.getEquipType(), character.getWeights());
        BigDecimal mainScore = ZERO;
        if (bestMainKey != null) {
            int mainWeight = weightOf(character.getWeights(), bestMainKey);
            BigDecimal mainValue = maxMainStatValues.getOrDefault(bestMainKey, ZERO);
            mainScore = calculateStatScore(bestMainKey, mainValue, mainWeight, scoreRatios)
                    .divide(FOUR, MATH_CONTEXT);
        }

        List<String> candidates = new ArrayList<>(SUBSTAT_SCORE_KEYS);
        if (bestMainKey != null && SUBSTAT_SCORE_KEYS.contains(bestMainKey)) {
            candidates.remove(bestMainKey);
        }
        List<SubstatCandidate> ranked = candidates.stream()
                .map(key -> new SubstatCandidate(
                        key,
                        weightOf(character.getWeights(), key),
                        maxSubstatValues.getOrDefault(key, ZERO),
                        scoreRatios.get(key)))
                .sorted(Comparator.comparingInt(SubstatCandidate::weight)
                        .reversed()
                        .thenComparing(SubstatCandidate::singleRollScore, Comparator.reverseOrder()))
                .limit(4)
                .toList();

        BigDecimal substatScore = ZERO;
        for (int i = 0; i < ranked.size(); i++) {
            SubstatCandidate candidate = ranked.get(i);
            if (candidate.weight() <= 0 || candidate.ratio() == null) {
                continue;
            }
            BigDecimal rollCount = i == 0 ? FIRST_SUBSTAT_ROLL_COUNT : OTHER_SUBSTAT_ROLL_COUNT;
            substatScore = substatScore.add(candidate.singleRollScore().multiply(rollCount));
        }
        return mainScore.add(substatScore);
    }

    // 主词条适配系数，包含花羽、充能主词条和异元素杯的特殊规则
    static BigDecimal calculateAdaptationCoefficient(ArtifactData artifact, CharacterData character) {
        String equipType = artifact.getEquipType();
        if (isFlowerOrFeather(equipType)) {
            return ONE;
        }
        String mainPropType = artifact.getMainStatPropType();
        if (CHARGE_EFFICIENCY.equals(mainPropType)) {
            return ONE;
        }
        int bestMainWeight = bestMainWeight(equipType, character.getWeights());
        if (bestMainWeight <= 0) {
            return ONE;
        }
        BigDecimal currentWeight = currentMainWeight(equipType, mainPropType, character);
        return ONE.add(currentWeight.divide(BigDecimal.valueOf(bestMainWeight), MATH_CONTEXT))
                .divide(TWO, MATH_CONTEXT);
    }

    static BigDecimal calculateCharacterScore(
            ArtifactData artifact,
            CharacterData character,
            Map<String, ScoreRatio> scoreRatios,
            Map<String, BigDecimal> maxMainStatValues,
            Map<String, BigDecimal> maxSubstatValues) {
        BigDecimal theoreticalMaxScore =
                calculateTheoreticalMaxScore(artifact, character, scoreRatios, maxMainStatValues, maxSubstatValues);
        if (theoreticalMaxScore.signum() <= 0) {
            return null;
        }
        BigDecimal mainScore = calculateMainStatScore(artifact, character, scoreRatios);
        BigDecimal substatScore = calculateSubstatScore(artifact, character, scoreRatios);
        BigDecimal globalCorrection = TARGET_SCORE.divide(theoreticalMaxScore, MATH_CONTEXT);
        BigDecimal adaptationCoefficient = calculateAdaptationCoefficient(artifact, character);
        return mainScore
                .add(substatScore)
                .multiply(globalCorrection, MATH_CONTEXT)
                .multiply(adaptationCoefficient, MATH_CONTEXT);
    }

    private static BigDecimal calculateStatScore(
            String scoreKey, BigDecimal value, int weight, Map<String, ScoreRatio> scoreRatios) {
        ScoreRatio ratio = scoreRatios.get(scoreKey);
        if (ratio == null || weight <= 0 || value.signum() == 0) {
            return ZERO;
        }
        BigDecimal numerator = value.multiply(ratio.getNumerator()).multiply(BigDecimal.valueOf(weight));
        BigDecimal denominator = ratio.getDenominator().multiply(HUNDRED);
        return numerator.divide(denominator, MATH_CONTEXT);
    }

    private static BigDecimal currentMainWeight(String equipType, String mainPropType, CharacterData character) {
        int ownElementWeight = weightOf(character.getWeights(), ELEMENT_ADD_HURT);
        boolean offElementCup = EQUIP_RING.equals(equipType)
                && !isBowOrCatalyst(character.getWeaponType())
                && CUSTOM_OFF_ELEMENT_CUP_PROP_TYPES.contains(mainPropType)
                && !mainPropType.equals(character.getElementDamagePropType());
        if (offElementCup) {
            return BigDecimal.valueOf(ownElementWeight).multiply(ELEMENT_CUP_WEIGHT_FACTOR);
        }
        if (ELEMENT_DAMAGE_PROP_TYPES.contains(mainPropType)
                && mainPropType.equals(character.getElementDamagePropType())) {
            return BigDecimal.valueOf(ownElementWeight);
        }
        return BigDecimal.valueOf(weightOf(character.getWeights(), mainPropType));
    }

    private static int mainStatScoreWeight(String mainPropType, CharacterData character) {
        if (ELEMENT_DAMAGE_PROP_TYPES.contains(mainPropType)) {
            if (mainPropType.equals(character.getElementDamagePropType())) {
                return weightOf(character.getWeights(), ELEMENT_ADD_HURT);
            }
            return 0;
        }
        return weightOf(character.getWeights(), mainPropType);
    }

    private static String mainStatScoreKey(String mainPropType) {
        return ELEMENT_DAMAGE_PROP_TYPES.contains(mainPropType) ? ELEMENT_ADD_HURT : mainPropType;
    }

    private static String bestMainKey(String equipType, Map<String, Integer> weights) {
        List<String> keys = legalMainScoreKeys(equipType);
        String bestKey = null;
        int bestWeight = -1;
        for (String key : keys) {
            int weight = weightOf(weights, key);
            if (weight > bestWeight) {
                bestWeight = weight;
                bestKey = key;
            }
        }
        return bestKey;
    }

    private static int bestMainWeight(String equipType, Map<String, Integer> weights) {
        String bestKey = bestMainKey(equipType, weights);
        return bestKey == null ? 0 : weightOf(weights, bestKey);
    }

    private static List<String> legalMainScoreKeys(String equipType) {
        return switch (equipType) {
            case EQUIP_BRACER, EQUIP_NECKLACE -> List.of();
            case EQUIP_SHOES -> SANDS_MAIN_SCORE_KEYS;
            case EQUIP_RING -> GOBLET_MAIN_SCORE_KEYS;
            case EQUIP_DRESS -> CIRCLET_MAIN_SCORE_KEYS;
            default -> throw new IllegalArgumentException("未知圣遗物部位类型: " + equipType);
        };
    }

    private static boolean isFlowerOrFeather(String equipType) {
        return EQUIP_BRACER.equals(equipType) || EQUIP_NECKLACE.equals(equipType);
    }

    private static boolean isBowOrCatalyst(String weaponType) {
        return WEAPON_BOW.equals(weaponType) || WEAPON_CATALYST.equals(weaponType);
    }

    private static boolean hasWeights(CharacterData character) {
        return character.getWeights() != null && !character.getWeights().isEmpty();
    }

    private static BigDecimal convertFlatStat(BigDecimal value, BigDecimal baseValue) {
        if (baseValue == null || baseValue.signum() <= 0) {
            return ZERO;
        }
        return value.divide(baseValue, MATH_CONTEXT).multiply(HUNDRED, MATH_CONTEXT);
    }

    private static int weightOf(Map<String, Integer> weights, String key) {
        if (weights == null || key == null) {
            return 0;
        }
        Integer weight = weights.get(key);
        return weight == null ? 0 : weight;
    }

    private static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private static BigDecimal roundFinal(BigDecimal value) {
        return value.setScale(1, RoundingMode.HALF_UP);
    }

    private record SubstatCandidate(String key, int weight, BigDecimal value, ScoreRatio ratio) {

        BigDecimal singleRollScore() {
            if (ratio == null || weight <= 0 || value.signum() == 0) {
                return ZERO;
            }
            return value.multiply(ratio.getNumerator())
                    .multiply(BigDecimal.valueOf(weight))
                    .divide(ratio.getDenominator().multiply(HUNDRED), MATH_CONTEXT);
        }
    }

    /** 单件圣遗物数据 */
    @Getter
    public static final class ArtifactData {

        private final String equipType;
        private final String mainStatPropType;
        private final BigDecimal mainStatValue;
        private final Map<String, BigDecimal> substats;

        /**
         * 创建圣遗物数据
         *
         * @param equipType       部位类型，使用 Enka 的 EQUIP_* 值
         * @param mainStatPropType 主词条类型
         * @param mainStatValue   主词条数值
         * @param substats        副词条，按词条类型索引
         */
        public ArtifactData(
                String equipType, String mainStatPropType, BigDecimal mainStatValue, Map<String, BigDecimal> substats) {
            this.equipType = Objects.requireNonNull(equipType, "equipType");
            this.mainStatPropType = mainStatPropType;
            this.mainStatValue = mainStatValue;
            this.substats = substats == null ? Map.of() : substats;
        }
    }

    /** 角色评分所需数据 */
    @Getter
    public static final class CharacterData {

        private final BigDecimal baseHp;
        private final BigDecimal baseAttack;
        private final BigDecimal baseDefense;
        private final String weaponType;
        private final String elementDamagePropType;
        private final Map<String, Integer> weights;

        /**
         * 创建角色数据
         *
         * @param baseHp                角色 90 级基础生命
         * @param baseAttack            角色 90 级基础攻击
         * @param baseDefense           角色 90 级基础防御
         * @param weaponType            武器类型
         * @param elementDamagePropType 角色自身元素伤害加成词条类型
         * @param weights              角色词条权重，按 FIGHT_PROP_* 类型索引
         */
        public CharacterData(
                BigDecimal baseHp,
                BigDecimal baseAttack,
                BigDecimal baseDefense,
                String weaponType,
                String elementDamagePropType,
                Map<String, Integer> weights) {
            this.baseHp = baseHp;
            this.baseAttack = baseAttack;
            this.baseDefense = baseDefense;
            this.weaponType = weaponType;
            this.elementDamagePropType = elementDamagePropType;
            this.weights = weights == null ? Map.of() : weights;
        }
    }

    /** 词条评分系数 */
    @Getter
    public static final class ScoreRatio {

        private final BigDecimal numerator;
        private final BigDecimal denominator;

        /**
         * 创建评分系数
         *
         * @param numerator   分子
         * @param denominator 分母，必须大于 0
         */
        public ScoreRatio(BigDecimal numerator, BigDecimal denominator) {
            this.numerator = Objects.requireNonNull(numerator, "numerator");
            this.denominator = Objects.requireNonNull(denominator, "denominator");
            if (denominator.signum() <= 0) {
                throw new IllegalArgumentException("评分系数分母必须大于 0");
            }
        }
    }

    /** 单件圣遗物评分结果 */
    @Getter
    public static final class ScoreResult {

        private final BigDecimal critScore;
        private final BigDecimal characterScore;

        /**
         * 创建评分结果
         *
         * @param critScore      双暴评分
         * @param characterScore 角色评分，无法计算时为 null
         */
        public ScoreResult(BigDecimal critScore, BigDecimal characterScore) {
            this.critScore = critScore;
            this.characterScore = characterScore;
        }
    }
}
