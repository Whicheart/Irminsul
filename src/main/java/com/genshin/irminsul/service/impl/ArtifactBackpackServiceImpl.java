package com.genshin.irminsul.service.impl;

import com.genshin.irminsul.common.BizException;
import com.genshin.irminsul.common.ErrorCode;
import com.genshin.irminsul.dto.artifact.BackpackArtifactListResponse;
import com.genshin.irminsul.dto.enka.EnkaResponse;
import com.genshin.irminsul.entity.account.Account;
import com.genshin.irminsul.entity.artifact.BackpackArtifact;
import com.genshin.irminsul.entity.reliquary.ReliquarySet;
import com.genshin.irminsul.repository.account.AccountRepository;
import com.genshin.irminsul.repository.artifact.BackpackArtifactRepository;
import com.genshin.irminsul.repository.reliquary.ReliquarySetRepository;
import com.genshin.irminsul.service.ArtifactBackpackService;
import com.genshin.irminsul.util.FightPropUtil;
import com.genshin.irminsul.util.TextMapChsUtil;
import com.genshin.irminsul.util.UidUtil;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 圣遗物背包业务实现 */
@Service
@RequiredArgsConstructor
public class ArtifactBackpackServiceImpl implements ArtifactBackpackService {

    // 装备类型：圣遗物
    private static final String ITEM_RELIQUARY = "ITEM_RELIQUARY";

    // 整数比较：降序且 null 排在最后
    private static final Comparator<Integer> DESC_NULLS_LAST = Comparator.nullsLast(Comparator.reverseOrder());

    // 背包圣遗物仓储
    private final BackpackArtifactRepository artifactRepository;

    // 平台账号仓储
    private final AccountRepository accountRepository;

    // 圣遗物套装仓储
    private final ReliquarySetRepository reliquarySetRepository;

    // 文本解析组件
    private final TextMapChsUtil textMapChsUtil;

    // JSON 序列化器
    private final JsonMapper jsonMapper;

    /**
     * 查询指定 UID 的圣遗物背包列表
     *
     * @param accountId  平台账号标识
     * @param uid        9 位原神 UID 文本
     * @param setIds     套装 ID 筛选，可选
     * @param ranks      稀有度筛选，可选
     * @param equipTypes 部位类型筛选，可选
     * @return 筛选后的圣遗物卡片与全部圣遗物的套装件数
     */
    @Override
    public BackpackArtifactListResponse getArtifacts(
            String accountId, String uid, List<Integer> setIds, List<Integer> ranks, List<String> equipTypes) {
        BackpackArtifactListResponse response = new BackpackArtifactListResponse();
        List<BackpackArtifactListResponse.BackpackArtifactItem> items = new ArrayList<>();
        List<BackpackArtifactListResponse.ArtifactSetCount> setCounts = new ArrayList<>();
        response.setArtifacts(items);
        response.setSetCounts(setCounts);

        validateRanks(ranks);
        int parsedUid = requireBoundUid(accountId, uid);
        List<BackpackArtifact> all = artifactRepository.findByAccountIdAndUid(accountId, parsedUid);
        if (all.isEmpty()) {
            return response;
        }

        Map<Integer, Integer> setMaxRankLevels = loadSetMaxRankLevels();
        Set<String> nameHashes = new LinkedHashSet<>();
        for (BackpackArtifact artifact : all) {
            nameHashes.add(artifact.getSetNameTextMapHash());
            nameHashes.add(artifact.getPieceNameTextMapHash());
        }
        Map<String, String> texts = textMapChsUtil.getTexts(nameHashes);

        List<BackpackArtifact> sorted = new ArrayList<>(all);
        sorted.sort((left, right) -> compareArtifacts(left, right, setMaxRankLevels));

        Set<Integer> setFilter = setIds == null ? Set.of() : new HashSet<>(setIds);
        Set<Integer> rankFilter = ranks == null ? Set.of() : new HashSet<>(ranks);
        Set<String> equipTypeFilter = equipTypes == null ? Set.of() : new HashSet<>(equipTypes);
        for (BackpackArtifact artifact : sorted) {
            if (!setFilter.isEmpty() && !setFilter.contains(artifact.getSetId())) {
                continue;
            }
            if (!rankFilter.isEmpty() && !rankFilter.contains(artifact.getRankLevel())) {
                continue;
            }
            if (!equipTypeFilter.isEmpty() && !equipTypeFilter.contains(artifact.getEquipType())) {
                continue;
            }
            items.add(buildItem(artifact, texts));
        }

        Map<Integer, Integer> counts = new LinkedHashMap<>();
        Map<Integer, String> setNames = new HashMap<>();
        for (BackpackArtifact artifact : all) {
            counts.merge(artifact.getSetId(), 1, Integer::sum);
            setNames.putIfAbsent(artifact.getSetId(), texts.get(artifact.getSetNameTextMapHash()));
        }
        counts.forEach((setId, count) -> {
            BackpackArtifactListResponse.ArtifactSetCount setCount =
                    new BackpackArtifactListResponse.ArtifactSetCount();
            setCount.setSetId(setId);
            setCount.setSetName(setNames.get(setId));
            setCount.setCount(count);
            setCounts.add(setCount);
        });
        setCounts.sort((left, right) -> compareSets(left.getSetId(), right.getSetId(), setMaxRankLevels));
        return response;
    }

    /**
     * 从指定 UID 的背包中删除一件圣遗物
     *
     * @param accountId  平台账号标识
     * @param uid        9 位原神 UID 文本
     * @param artifactId 背包条目标识
     */
    @Override
    public void deleteArtifact(String accountId, String uid, String artifactId) {
        int parsedUid = requireBoundUid(accountId, uid);
        if (artifactId == null || artifactId.isBlank()) {
            throw new BizException(ErrorCode.BACKPACK_ARTIFACT_NOT_FOUND);
        }
        BackpackArtifact artifact = artifactRepository.findById(artifactId).orElse(null);
        if (artifact == null
                || !accountId.equals(artifact.getAccountId())
                || !Integer.valueOf(parsedUid).equals(artifact.getUid())) {
            throw new BizException(ErrorCode.BACKPACK_ARTIFACT_NOT_FOUND);
        }
        artifactRepository.delete(artifact);
    }

    /**
     * 把一次完整成功的 Enka 响应中的已装备圣遗物加入指定 UID 的背包
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     * @param response  完整成功的 Enka 响应
     */
    @Override
    public void importArtifacts(String accountId, Integer uid, EnkaResponse response) {
        if (response == null || response.getRoot() == null) {
            return;
        }
        JsonNode avatars = response.getRoot().get("avatarInfoList");
        if (avatars == null || !avatars.isArray()) {
            return;
        }

        List<BackpackArtifact> existing = artifactRepository.findByAccountIdAndUid(accountId, uid);
        Set<String> knownKeys = new HashSet<>();
        for (BackpackArtifact artifact : existing) {
            if (artifact.getIdentityKey() != null) {
                knownKeys.add(artifact.getIdentityKey());
            }
        }

        List<BackpackArtifact> additions = new ArrayList<>();
        for (JsonNode avatar : avatars) {
            if (avatar == null || !avatar.isObject()) {
                continue;
            }
            JsonNode equipList = avatar.get("equipList");
            if (equipList == null || !equipList.isArray()) {
                continue;
            }
            for (JsonNode equip : equipList) {
                if (equip == null || !equip.isObject()) {
                    continue;
                }
                JsonNode flat = equip.get("flat");
                JsonNode itemType = flat == null ? null : flat.get("itemType");
                if (itemType == null || !itemType.isTextual() || !ITEM_RELIQUARY.equals(itemType.asText())) {
                    continue;
                }
                BackpackArtifact artifact = toBackpackArtifact(accountId, uid, equip);
                if (artifact != null && knownKeys.add(artifact.getIdentityKey())) {
                    additions.add(artifact);
                }
            }
        }
        if (!additions.isEmpty()) {
            artifactRepository.saveAll(additions);
        }
    }

    /**
     * 删除账号下指定 UID 的全部背包圣遗物
     *
     * @param accountId 平台账号标识
     * @param uid       UID
     */
    @Override
    public void deleteByUid(String accountId, Integer uid) {
        artifactRepository.deleteByAccountIdAndUid(accountId, uid);
    }

    /**
     * 删除账号下全部背包圣遗物
     *
     * @param accountId 平台账号标识
     */
    @Override
    public void deleteByAccount(String accountId) {
        artifactRepository.deleteByAccountId(accountId);
    }

    // 校验稀有度筛选参数
    private static void validateRanks(List<Integer> ranks) {
        if (ranks == null) {
            return;
        }
        for (Integer rank : ranks) {
            if (rank == null || rank < 1 || rank > 5) {
                throw new BizException(ErrorCode.INVALID_PARAMETER);
            }
        }
    }

    // 校验路径 UID 格式并确认 UID 已绑定到当前账号
    private int requireBoundUid(String accountId, String uid) {
        Integer parsedUid = UidUtil.parseUid(uid);
        if (parsedUid == null) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }
        Account account = loadAccount(accountId);
        List<Integer> boundUids = account.getBoundUids() == null ? List.of() : account.getBoundUids();
        if (!boundUids.contains(parsedUid)) {
            throw new BizException(ErrorCode.UID_NOT_BOUND);
        }
        return parsedUid;
    }

    // 读取账号，账号已不存在时按会话失效处理
    private Account loadAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return accountRepository.findById(accountId).orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
    }

    // 读取全部圣遗物套装的最高星级，用于沿用百科列表的套装顺序
    private Map<Integer, Integer> loadSetMaxRankLevels() {
        Map<Integer, Integer> result = new HashMap<>();
        for (ReliquarySet set : reliquarySetRepository.findAll()) {
            if (set != null && set.getId() != null) {
                result.put(set.getId(), set.getMaxRankLevel());
            }
        }
        return result;
    }

    // 组装圣遗物卡片
    private static BackpackArtifactListResponse.BackpackArtifactItem buildItem(
            BackpackArtifact artifact, Map<String, String> texts) {
        BackpackArtifactListResponse.BackpackArtifactItem item =
                new BackpackArtifactListResponse.BackpackArtifactItem();
        item.setId(artifact.getId());
        item.setSetId(artifact.getSetId());
        item.setSetName(texts.get(artifact.getSetNameTextMapHash()));
        item.setEquipType(artifact.getEquipType());
        item.setPieceName(texts.get(artifact.getPieceNameTextMapHash()));
        item.setIconName(artifact.getIconName());
        item.setRankLevel(artifact.getRankLevel());
        item.setLevel(artifact.getLevel());
        item.setMainStat(buildStat(artifact.getMainPropId(), artifact.getMainPropValue()));
        List<BackpackArtifactListResponse.BackpackStat> substats = new ArrayList<>();
        if (artifact.getSubstats() != null) {
            for (BackpackArtifact.SubStat subStat : artifact.getSubstats()) {
                substats.add(buildStat(subStat.getPropType(), subStat.getValue()));
            }
        }
        item.setSubstats(substats);
        return item;
    }

    // 组装单条属性
    private static BackpackArtifactListResponse.BackpackStat buildStat(String propType, Double value) {
        BackpackArtifactListResponse.BackpackStat stat = new BackpackArtifactListResponse.BackpackStat();
        stat.setPropType(propType);
        stat.setName(FightPropUtil.translateStat(propType));
        stat.setValue(value);
        return stat;
    }

    // 组装背包条目；仅在完整成功响应进入本方法
    private BackpackArtifact toBackpackArtifact(String accountId, Integer uid, JsonNode equip) {
        JsonNode flat = equip.get("flat");
        JsonNode reliquary = equip.get("reliquary");
        if (flat == null || reliquary == null) {
            return null;
        }
        JsonNode rawLevel = reliquary.get("level");
        JsonNode setId = flat.get("setId");
        JsonNode rankLevel = flat.get("rankLevel");
        JsonNode mainStat = flat.get("reliquaryMainstat");
        if (rawLevel == null
                || setId == null
                || rankLevel == null
                || mainStat == null
                || !rawLevel.isNumber()
                || !setId.isNumber()
                || !rankLevel.isNumber()) {
            return null;
        }
        JsonNode mainPropId = mainStat.get("mainPropId");
        JsonNode mainValue = statValueNode(mainStat);
        if (mainPropId == null || !mainPropId.isTextual() || mainValue == null || !mainValue.isNumber()) {
            return null;
        }

        int displayLevel = Math.max(0, rawLevel.asInt() - 1);
        List<BackpackArtifact.SubStat> substats = new ArrayList<>();
        JsonNode rawSubstats = flat.get("reliquarySubstats");
        if (rawSubstats != null && rawSubstats.isArray()) {
            for (JsonNode rawStat : rawSubstats) {
                if (rawStat == null || !rawStat.isObject()) {
                    continue;
                }
                JsonNode propId = rawStat.get("appendPropId");
                JsonNode value = statValueNode(rawStat);
                if (propId == null || !propId.isTextual() || value == null || !value.isNumber()) {
                    continue;
                }
                BackpackArtifact.SubStat subStat = new BackpackArtifact.SubStat();
                subStat.setPropType(propId.asText());
                subStat.setValue(value.asDouble());
                substats.add(subStat);
            }
        }

        String pieceNameHash = flat.get("nameTextMapHash") == null
                ? null
                : flat.get("nameTextMapHash").asText();
        String setNameHash = flat.get("setNameTextMapHash") == null
                ? null
                : flat.get("setNameTextMapHash").asText();
        BackpackArtifact artifact = new BackpackArtifact();
        artifact.setId(UUID.randomUUID().toString());
        artifact.setAccountId(accountId);
        artifact.setUid(uid);
        artifact.setSetId(setId.asInt());
        artifact.setSetNameTextMapHash(setNameHash);
        artifact.setPieceNameTextMapHash(pieceNameHash);
        artifact.setIconName(flat.get("icon") == null ? null : flat.get("icon").asText());
        artifact.setEquipType(
                flat.get("equipType") == null ? null : flat.get("equipType").asText());
        artifact.setRankLevel(rankLevel.asInt());
        artifact.setLevel(displayLevel);
        artifact.setMainPropId(mainPropId.asText());
        artifact.setMainPropValue(mainValue.asDouble());
        artifact.setSubstats(substats);
        artifact.setIdentityKey(buildIdentityKey(
                setId.asInt(),
                pieceNameHash,
                rankLevel.asInt(),
                displayLevel,
                mainPropId.asText(),
                mainValue.asDouble(),
                substats));
        artifact.setRawJson(jsonMapper.writeValueAsString(equip));
        return artifact;
    }

    // 读取属性数值字段，兼容 statValue 与文档中的 propValue
    private static JsonNode statValueNode(JsonNode stat) {
        JsonNode value = stat.get("statValue");
        if (value == null || value.isNull()) {
            value = stat.get("propValue");
        }
        return value;
    }

    // 构造同账号同 UID 内判定同一件圣遗物的规范化标识
    static String buildIdentityKey(
            int setId,
            String pieceNameHash,
            int rankLevel,
            int level,
            String mainPropId,
            double mainPropValue,
            List<BackpackArtifact.SubStat> substats) {
        StringBuilder builder = new StringBuilder();
        builder.append(setId)
                .append('|')
                .append(pieceNameHash == null ? "" : pieceNameHash)
                .append('|')
                .append(rankLevel)
                .append('|')
                .append(level)
                .append('|')
                .append(mainPropId)
                .append('=')
                .append(formatNumber(mainPropValue));
        for (BackpackArtifact.SubStat substat : substats) {
            builder.append('|').append(substat.getPropType()).append(':').append(formatNumber(substat.getValue()));
        }
        return builder.toString();
    }

    // 归一化数值文本，避免 4780 与 4780.0 被判定为不同值
    static String formatNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    // 圣遗物排序：星级降序、套装顺序、部位顺序，最后以条目标识兜底
    private static int compareArtifacts(
            BackpackArtifact left, BackpackArtifact right, Map<Integer, Integer> setMaxRankLevels) {
        int result = Integer.compare(rankValue(right.getRankLevel()), rankValue(left.getRankLevel()));
        if (result != 0) {
            return result;
        }
        result = compareSets(left.getSetId(), right.getSetId(), setMaxRankLevels);
        if (result != 0) {
            return result;
        }
        result = Integer.compare(equipTypeOrder(left.getEquipType()), equipTypeOrder(right.getEquipType()));
        if (result != 0) {
            return result;
        }
        String leftId = left.getId();
        String rightId = right.getId();
        if (leftId == null) {
            return rightId == null ? 0 : 1;
        }
        return rightId == null ? -1 : leftId.compareTo(rightId);
    }

    // 空星级按 0 处理，保证有星级的条目在前
    private static int rankValue(Integer rankLevel) {
        return rankLevel == null ? 0 : rankLevel;
    }

    // 套装顺序沿用百科列表：maxRankLevel 降序，再套装 ID 降序；数据缺失的排在后面
    private static int compareSets(Integer leftSetId, Integer rightSetId, Map<Integer, Integer> setMaxRankLevels) {
        Integer leftMax = leftSetId == null ? null : setMaxRankLevels.get(leftSetId);
        Integer rightMax = rightSetId == null ? null : setMaxRankLevels.get(rightSetId);
        int result = DESC_NULLS_LAST.compare(leftMax, rightMax);
        if (result != 0) {
            return result;
        }
        return DESC_NULLS_LAST.compare(leftSetId, rightSetId);
    }

    // 部位顺序：花、羽、沙、杯、头，未知部位排在后面
    private static int equipTypeOrder(String equipType) {
        if (equipType == null) {
            return 5;
        }
        return switch (equipType) {
            case "EQUIP_BRACER" -> 0;
            case "EQUIP_NECKLACE" -> 1;
            case "EQUIP_SHOES" -> 2;
            case "EQUIP_RING" -> 3;
            case "EQUIP_DRESS" -> 4;
            default -> 5;
        };
    }
}
