package com.genshin.irminsul.service.impl;

import com.genshin.irminsul.common.BizException;
import com.genshin.irminsul.common.ErrorCode;
import com.genshin.irminsul.dto.account.AccountOverviewResponse;
import com.genshin.irminsul.dto.account.AccountResponse;
import com.genshin.irminsul.dto.enka.EnkaFetchResponse;
import com.genshin.irminsul.dto.enka.EnkaResponse;
import com.genshin.irminsul.dto.playerdata.CharacterListResponse;
import com.genshin.irminsul.dto.playerdata.CharacterPanelResponse;
import com.genshin.irminsul.entity.ProudSkill;
import com.genshin.irminsul.entity.account.Account;
import com.genshin.irminsul.entity.avatar.Avatar;
import com.genshin.irminsul.entity.avatar.AvatarTalent;
import com.genshin.irminsul.entity.playerdata.UidSnapshot;
import com.genshin.irminsul.repository.ProudSkillRepository;
import com.genshin.irminsul.repository.account.AccountRepository;
import com.genshin.irminsul.repository.avatar.AvatarCodexRepository;
import com.genshin.irminsul.repository.avatar.AvatarRepository;
import com.genshin.irminsul.repository.avatar.AvatarSkillRepository;
import com.genshin.irminsul.repository.avatar.AvatarTalentRepository;
import com.genshin.irminsul.repository.playerdata.UidSnapshotRepository;
import com.genshin.irminsul.service.AccountService;
import com.genshin.irminsul.service.EnkaService;
import com.genshin.irminsul.service.PlayerDataService;
import com.genshin.irminsul.service.PlayerDataSnapshotService;
import com.genshin.irminsul.util.FightPropUtil;
import com.genshin.irminsul.util.TextMapChsUtil;
import com.genshin.irminsul.util.UidUtil;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 个人游戏数据业务实现 */
@Service
@RequiredArgsConstructor
public class PlayerDataServiceImpl implements PlayerDataService {

    // 装备类型：武器
    private static final String ITEM_WEAPON = "ITEM_WEAPON";

    // 装备类型：圣遗物
    private static final String ITEM_RELIQUARY = "ITEM_RELIQUARY";

    // 面板展示的 Enka 属性 ID 顺序
    private static final int[] PANEL_PROP_IDS = {2000, 2001, 2002, 28, 20, 22, 23, 26, 30, 40, 41, 42, 43, 44, 45, 46};

    // 整数比较：降序且 null 排在最后
    private static final Comparator<Integer> DESC_NULLS_LAST = Comparator.nullsLast(Comparator.reverseOrder());

    // 日志
    private static final Logger log = LoggerFactory.getLogger(PlayerDataServiceImpl.class);

    // 平台账号仓储
    private final AccountRepository accountRepository;

    // 平台账号业务，用于总览中的账号摘要
    private final AccountService accountService;

    // UID 数据快照仓储
    private final UidSnapshotRepository uidSnapshotRepository;

    // Enka 数据获取业务
    private final EnkaService enkaService;

    // 个人游戏数据快照保存业务
    private final PlayerDataSnapshotService playerDataSnapshotService;

    // JSON 解析器
    private final JsonMapper jsonMapper;

    // 文本解析组件
    private final TextMapChsUtil textMapChsUtil;

    // 角色仓储
    private final AvatarRepository avatarRepository;

    // 角色图鉴仓储
    private final AvatarCodexRepository avatarCodexRepository;

    // 角色技能仓储
    private final AvatarSkillRepository avatarSkillRepository;

    // 角色命座仓储
    private final AvatarTalentRepository avatarTalentRepository;

    // 天赋技能仓储
    private final ProudSkillRepository proudSkillRepository;

    /**
     * 手动刷新指定 UID 的 Enka 数据
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     */
    @Override
    public void refreshUid(String accountId, String uid) {
        int parsedUid = requireBoundUid(accountId, uid);

        EnkaFetchResponse fetch;
        try {
            fetch = enkaService.fetch(parsedUid);
        } catch (RuntimeException e) {
            log.error("刷新时获取数据异常: accountId={}, uid={}", accountId, parsedUid, e);
            throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
        }
        EnkaFetchResponse.Status status = fetch.getStatus();
        if (status == null) {
            log.error("刷新获取结果缺少状态: accountId={}, uid={}", accountId, parsedUid);
            throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
        }

        switch (status) {
            case SUCCESS -> {
                EnkaResponse response = fetch.getResponse();
                if (response == null) {
                    log.error("刷新成功结果缺少响应数据: accountId={}, uid={}", accountId, parsedUid);
                    throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
                }
                try {
                    playerDataSnapshotService.saveSuccessfulFetch(accountId, parsedUid, response);
                } catch (RuntimeException e) {
                    log.error("刷新后保存数据异常: accountId={}, uid={}", accountId, parsedUid, e);
                    throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
                }
            }
            case RATE_LIMITED -> throw new BizException(ErrorCode.REFRESH_TOO_FREQUENT);
            case UID_NOT_FOUND -> throw new BizException(ErrorCode.UID_NOT_FOUND);
            case INVALID_UID -> throw new BizException(ErrorCode.INVALID_PARAMETER);
            case USER_SIDE -> throw new BizException(ErrorCode.SHOWCASE_UNAVAILABLE);
            case ENKA_FAILURE -> throw new BizException(ErrorCode.ENKA_UNAVAILABLE);
            case INTERNAL_ERROR -> throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
        }
    }

    /**
     * 查询指定 UID 的总览
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 账号摘要与指定 UID 的玩家信息
     */
    @Override
    public AccountOverviewResponse getOverview(String accountId, String uid) {
        int parsedUid = requireBoundUid(accountId, uid);
        AccountResponse account = accountService.getAccount(accountId);
        AccountOverviewResponse response = new AccountOverviewResponse();
        response.setAccount(account);
        UidSnapshot snapshot = uidSnapshotRepository
                .findByAccountIdAndUid(accountId, parsedUid)
                .orElse(null);
        if (snapshot == null) {
            return response;
        }

        JsonNode root = readSnapshot(snapshot);
        JsonNode playerInfo = root.get("playerInfo");
        JsonNode profileUnavailableNode = root.get("profileUnavailable");
        boolean profileUnavailable = profileUnavailableNode != null
                && !profileUnavailableNode.isNull()
                && profileUnavailableNode.asBoolean();
        response.setRegion(snapshot.getRegion());
        response.setPlayerInfo(playerInfo);
        response.setProfileUnavailable(profileUnavailable);
        return response;
    }

    /**
     * 查询指定 UID 的展示柜角色列表
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 角色简要列表
     */
    @Override
    public CharacterListResponse getCharacters(String accountId, String uid) {
        int parsedUid = requireBoundUid(accountId, uid);
        CharacterListResponse response = new CharacterListResponse();
        List<CharacterListResponse.CharacterBrief> characters = new ArrayList<>();
        response.setCharacters(characters);
        UidSnapshot snapshot = uidSnapshotRepository
                .findByAccountIdAndUid(accountId, parsedUid)
                .orElse(null);
        if (snapshot == null) {
            return response;
        }
        JsonNode root = readSnapshot(snapshot);
        JsonNode avatars = root.get("avatarInfoList");
        if (avatars == null || !avatars.isArray() || avatars.isEmpty()) {
            return response;
        }

        Map<Integer, AvatarRepository.AvatarBriefView> briefs = new HashMap<>();
        for (AvatarRepository.AvatarBriefView brief : avatarRepository.findAllBrief()) {
            if (brief != null && brief.getId() != null) {
                briefs.put(brief.getId(), brief);
            }
        }
        Map<Integer, Integer> sortIds = new HashMap<>();
        for (AvatarCodexRepository.AvatarCodexBriefView codex : avatarCodexRepository.findAllBrief()) {
            if (codex != null && codex.getId() != null) {
                sortIds.put(codex.getId(), codex.getSortId());
            }
        }

        Set<String> nameHashes = new LinkedHashSet<>();
        for (JsonNode avatar : avatars) {
            if (avatar == null || !avatar.isObject()) {
                continue;
            }
            JsonNode avatarIdNode = avatar.get("avatarId");
            if (avatarIdNode == null || !avatarIdNode.isNumber()) {
                continue;
            }
            int avatarId = avatarIdNode.asInt();
            CharacterListResponse.CharacterBrief brief = new CharacterListResponse.CharacterBrief();
            brief.setAvatarId(avatarId);
            brief.setLevel(readAvatarLevel(avatar));
            AvatarRepository.AvatarBriefView view = briefs.get(avatarId);
            if (view != null) {
                brief.setIconName(view.getIconName());
                nameHashes.add(view.getNameTextMapHash());
            }
            characters.add(brief);
        }

        Map<String, String> texts = textMapChsUtil.getTexts(nameHashes);
        for (CharacterListResponse.CharacterBrief brief : characters) {
            AvatarRepository.AvatarBriefView view = briefs.get(brief.getAvatarId());
            if (view != null) {
                brief.setName(texts.get(view.getNameTextMapHash()));
            }
        }
        characters.sort((left, right) -> {
            int result = DESC_NULLS_LAST.compare(sortIds.get(left.getAvatarId()), sortIds.get(right.getAvatarId()));
            if (result != 0) {
                return result;
            }
            return DESC_NULLS_LAST.compare(left.getAvatarId(), right.getAvatarId());
        });
        return response;
    }

    /**
     * 查询指定 UID 的展示柜中指定角色的面板
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @param avatarId  角色 ID
     * @return 角色面板
     */
    @Override
    public CharacterPanelResponse getCharacterPanel(String accountId, String uid, Integer avatarId) {
        if (avatarId == null) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }
        int parsedUid = requireBoundUid(accountId, uid);
        UidSnapshot snapshot = uidSnapshotRepository
                .findByAccountIdAndUid(accountId, parsedUid)
                .orElse(null);
        if (snapshot == null) {
            throw new BizException(ErrorCode.CHARACTER_DATA_NOT_FOUND);
        }
        JsonNode root = readSnapshot(snapshot);
        JsonNode avatarNode = findAvatarNode(root, avatarId);
        if (avatarNode == null) {
            throw new BizException(ErrorCode.CHARACTER_DATA_NOT_FOUND);
        }
        return buildCharacterPanel(avatarId, avatarNode);
    }

    // 在快照中查找指定角色条目
    private static JsonNode findAvatarNode(JsonNode root, int avatarId) {
        JsonNode avatars = root.get("avatarInfoList");
        if (avatars == null || !avatars.isArray()) {
            return null;
        }
        for (JsonNode avatar : avatars) {
            if (avatar == null || !avatar.isObject()) {
                continue;
            }
            JsonNode avatarIdNode = avatar.get("avatarId");
            if (avatarIdNode != null && avatarIdNode.isNumber() && avatarIdNode.asInt() == avatarId) {
                return avatar;
            }
        }
        return null;
    }

    // 组装角色面板 DTO
    private CharacterPanelResponse buildCharacterPanel(int avatarId, JsonNode avatarNode) {
        CharacterPanelResponse response = new CharacterPanelResponse();
        response.setAvatarId(avatarId);
        response.setLevel(readAvatarLevel(avatarNode));

        Set<String> textHashes = new LinkedHashSet<>();
        Avatar avatar = avatarRepository.findById(avatarId).orElse(null);
        if (avatar != null) {
            textHashes.add(avatar.getNameTextMapHash());
            response.setIconName(avatar.getIconName());
        }

        List<Integer> talentIds = readIntegerList(avatarNode.get("talentIdList"));
        response.setConstellationCount(talentIds.size());
        JsonNode fetterInfo = avatarNode.get("fetterInfo");
        JsonNode expLevel = fetterInfo == null ? null : fetterInfo.get("expLevel");
        if (expLevel != null && expLevel.isNumber()) {
            response.setFriendshipLevel(expLevel.asInt());
        }

        List<SkillLevel> skillLevels = readSkillLevels(avatarNode.get("skillLevelMap"));
        Map<Integer, AvatarSkillRepository.AvatarSkillBriefView> skillViews = new HashMap<>();
        if (!skillLevels.isEmpty()) {
            List<Integer> skillIds =
                    skillLevels.stream().map(item -> item.skillId).toList();
            for (AvatarSkillRepository.AvatarSkillBriefView view : avatarSkillRepository.findBriefByIdIn(skillIds)) {
                if (view != null && view.getId() != null) {
                    skillViews.put(view.getId(), view);
                }
            }
        }
        List<CombatTalentDraft> combatTalentDrafts = new ArrayList<>();
        for (SkillLevel skillLevel : skillLevels) {
            AvatarSkillRepository.AvatarSkillBriefView view = skillViews.get(skillLevel.skillId);
            if (view != null) {
                textHashes.add(view.getNameTextMapHash());
            }
            combatTalentDrafts.add(new CombatTalentDraft(skillLevel.skillId, skillLevel.level, view));
        }

        List<Integer> inherentProudSkillIds = readIntegerList(avatarNode.get("inherentProudSkillList"));
        Map<Integer, ProudSkill> proudSkills = new HashMap<>();
        if (!inherentProudSkillIds.isEmpty()) {
            for (ProudSkill proudSkill : proudSkillRepository.findAllById(inherentProudSkillIds)) {
                if (proudSkill != null && proudSkill.getId() != null) {
                    proudSkills.put(proudSkill.getId(), proudSkill);
                }
            }
        }
        List<PassiveTalentDraft> passiveTalentDrafts = new ArrayList<>();
        for (Integer proudSkillId : inherentProudSkillIds) {
            ProudSkill proudSkill = proudSkills.get(proudSkillId);
            if (proudSkill != null) {
                textHashes.add(proudSkill.getNameTextMapHash());
                textHashes.add(proudSkill.getDescTextMapHash());
            }
            passiveTalentDrafts.add(new PassiveTalentDraft(proudSkillId, proudSkill));
        }

        Map<Integer, AvatarTalent> talents = new HashMap<>();
        if (!talentIds.isEmpty()) {
            for (AvatarTalent talent : avatarTalentRepository.findByIdIn(talentIds)) {
                if (talent != null && talent.getId() != null) {
                    talents.put(talent.getId(), talent);
                }
            }
        }
        List<ConstellationDraft> constellationDrafts = new ArrayList<>();
        for (Integer talentId : talentIds) {
            AvatarTalent talent = talents.get(talentId);
            if (talent != null) {
                textHashes.add(talent.getNameTextMapHash());
                textHashes.add(talent.getDescTextMapHash());
                textHashes.add(talent.getDescExtraTextMapHash());
            }
            constellationDrafts.add(new ConstellationDraft(talentId, talent));
        }

        WeaponDraft weaponDraft = null;
        List<ArtifactDraft> artifactDrafts = new ArrayList<>();
        JsonNode equipList = avatarNode.get("equipList");
        if (equipList != null && equipList.isArray()) {
            for (JsonNode equip : equipList) {
                if (equip == null || !equip.isObject()) {
                    continue;
                }
                JsonNode flat = equip.get("flat");
                if (flat == null || !flat.isObject()) {
                    continue;
                }
                JsonNode itemTypeNode = flat.get("itemType");
                if (itemTypeNode == null || !itemTypeNode.isTextual()) {
                    continue;
                }
                if (ITEM_WEAPON.equals(itemTypeNode.asText()) && weaponDraft == null) {
                    weaponDraft = buildWeaponDraft(equip, flat, textHashes);
                } else if (ITEM_RELIQUARY.equals(itemTypeNode.asText())) {
                    ArtifactDraft artifactDraft = buildArtifactDraft(equip, flat, textHashes);
                    if (artifactDraft != null) {
                        artifactDrafts.add(artifactDraft);
                    }
                }
            }
        }

        Map<String, String> texts = textMapChsUtil.getTexts(textHashes);
        if (avatar != null) {
            response.setName(texts.get(avatar.getNameTextMapHash()));
        }

        List<CharacterPanelResponse.CombatTalent> combatTalents = new ArrayList<>();
        for (CombatTalentDraft draft : combatTalentDrafts) {
            CharacterPanelResponse.CombatTalent talent = new CharacterPanelResponse.CombatTalent();
            talent.setSkillId(draft.skillId);
            talent.setLevel(draft.level);
            if (draft.view != null) {
                talent.setName(texts.get(draft.view.getNameTextMapHash()));
                talent.setIconName(draft.view.getSkillIcon());
            }
            combatTalents.add(talent);
        }
        response.setCombatTalents(combatTalents);

        List<CharacterPanelResponse.PassiveTalent> passiveTalents = new ArrayList<>();
        for (PassiveTalentDraft draft : passiveTalentDrafts) {
            CharacterPanelResponse.PassiveTalent talent = new CharacterPanelResponse.PassiveTalent();
            talent.setProudSkillId(draft.proudSkillId);
            if (draft.proudSkill != null) {
                talent.setName(texts.get(draft.proudSkill.getNameTextMapHash()));
                talent.setDesc(texts.get(draft.proudSkill.getDescTextMapHash()));
                talent.setIconName(draft.proudSkill.getIcon());
            }
            passiveTalents.add(talent);
        }
        response.setPassiveTalents(passiveTalents);

        List<CharacterPanelResponse.PanelConstellation> constellations = new ArrayList<>();
        for (ConstellationDraft draft : constellationDrafts) {
            CharacterPanelResponse.PanelConstellation constellation = new CharacterPanelResponse.PanelConstellation();
            constellation.setTalentId(draft.talentId);
            if (draft.talent != null) {
                constellation.setName(texts.get(draft.talent.getNameTextMapHash()));
                constellation.setDesc(texts.get(draft.talent.getDescTextMapHash()));
                constellation.setDescExtra(texts.get(draft.talent.getDescExtraTextMapHash()));
                constellation.setIconName(draft.talent.getIcon());
            }
            constellations.add(constellation);
        }
        response.setConstellations(constellations);

        if (weaponDraft != null) {
            CharacterPanelResponse.PanelWeapon weapon = new CharacterPanelResponse.PanelWeapon();
            weapon.setItemId(weaponDraft.itemId);
            weapon.setName(texts.get(weaponDraft.nameTextMapHash));
            weapon.setIconName(weaponDraft.iconName);
            weapon.setRankLevel(weaponDraft.rankLevel);
            weapon.setLevel(weaponDraft.level);
            weapon.setPromoteLevel(weaponDraft.promoteLevel);
            weapon.setRefinement(weaponDraft.refinement);
            weapon.setStats(weaponDraft.stats);
            response.setWeapon(weapon);
        }

        List<CharacterPanelResponse.PanelArtifact> artifacts = new ArrayList<>();
        for (ArtifactDraft draft : artifactDrafts) {
            CharacterPanelResponse.PanelArtifact artifact = new CharacterPanelResponse.PanelArtifact();
            artifact.setSetId(draft.setId);
            artifact.setSetName(texts.get(draft.setNameTextMapHash));
            artifact.setEquipType(draft.equipType);
            artifact.setPieceName(texts.get(draft.pieceNameTextMapHash));
            artifact.setIconName(draft.iconName);
            artifact.setRankLevel(draft.rankLevel);
            artifact.setLevel(draft.level);
            artifact.setMainStat(draft.mainStat);
            artifact.setSubstats(draft.substats);
            artifacts.add(artifact);
        }
        response.setArtifacts(artifacts);
        response.setAttributes(buildAttributes(avatarNode.get("fightPropMap")));
        return response;
    }

    // 读取技能等级映射
    private static List<SkillLevel> readSkillLevels(JsonNode skillLevelMap) {
        List<SkillLevel> result = new ArrayList<>();
        if (skillLevelMap == null || !skillLevelMap.isObject()) {
            return result;
        }
        for (Map.Entry<String, JsonNode> entry : skillLevelMap.properties()) {
            Integer skillId = parseIntegerText(entry.getKey());
            JsonNode levelNode = entry.getValue();
            if (skillId != null && levelNode != null && levelNode.isNumber()) {
                result.add(new SkillLevel(skillId, levelNode.asInt()));
            }
        }
        return result;
    }

    // 读取整数数组，忽略非数字元素
    private static List<Integer> readIntegerList(JsonNode array) {
        List<Integer> result = new ArrayList<>();
        if (array == null || !array.isArray()) {
            return result;
        }
        for (JsonNode node : array) {
            if (node != null && node.isNumber()) {
                result.add(node.asInt());
            }
        }
        return result;
    }

    // 读取角色等级
    private static Integer readAvatarLevel(JsonNode avatar) {
        JsonNode propMap = avatar.get("propMap");
        JsonNode levelProp = propMap == null ? null : propMap.get("4001");
        if (levelProp == null) {
            return null;
        }
        JsonNode value = levelProp.get("val");
        if (value == null || value.isNull()) {
            value = levelProp.get("ival");
        }
        return parseIntegerNode(value);
    }

    // 解析数字节点或数字文本节点
    private static Integer parseIntegerNode(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.asInt();
        }
        if (!node.isTextual()) {
            return null;
        }
        try {
            return new BigDecimal(node.asText().trim()).intValue();
        } catch (NumberFormatException e) {
            log.warn("角色等级无法解析: {}", node.asText(), e);
            return null;
        }
    }

    // 解析整数文本
    private static Integer parseIntegerText(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            log.warn("技能 ID 无法解析: {}", text, e);
            return null;
        }
    }

    // 组装武器临时数据
    private static WeaponDraft buildWeaponDraft(JsonNode equip, JsonNode flat, Set<String> textHashes) {
        JsonNode weapon = equip.get("weapon");
        if (weapon == null || !weapon.isObject()) {
            return null;
        }
        Integer itemId = intValue(equip.get("itemId"));
        Integer rankLevel = intValue(flat.get("rankLevel"));
        Integer level = intValue(weapon.get("level"));
        if (itemId == null || rankLevel == null || level == null) {
            return null;
        }
        String nameTextMapHash = textValue(flat.get("nameTextMapHash"));
        if (nameTextMapHash != null) {
            textHashes.add(nameTextMapHash);
        }
        return new WeaponDraft(
                itemId,
                nameTextMapHash,
                textValue(flat.get("icon")),
                rankLevel,
                level,
                intValue(weapon.get("promoteLevel")),
                readRefinement(weapon.get("affixMap")),
                buildStats(flat.get("weaponStats")));
    }

    // 读取精炼等级
    private static Integer readRefinement(JsonNode affixMap) {
        if (affixMap == null || !affixMap.isObject()) {
            return null;
        }
        for (Map.Entry<String, JsonNode> entry : affixMap.properties()) {
            JsonNode value = entry.getValue();
            if (value != null && value.isNumber()) {
                return value.asInt() + 1;
            }
        }
        return null;
    }

    // 组装圣遗物临时数据
    private static ArtifactDraft buildArtifactDraft(JsonNode equip, JsonNode flat, Set<String> textHashes) {
        JsonNode reliquary = equip.get("reliquary");
        if (reliquary == null || !reliquary.isObject()) {
            return null;
        }
        Integer rawLevel = intValue(reliquary.get("level"));
        Integer setId = intValue(flat.get("setId"));
        Integer rankLevel = intValue(flat.get("rankLevel"));
        String setNameTextMapHash = textValue(flat.get("setNameTextMapHash"));
        String pieceNameTextMapHash = textValue(flat.get("nameTextMapHash"));
        if (rawLevel == null
                || setId == null
                || rankLevel == null
                || setNameTextMapHash == null
                || pieceNameTextMapHash == null) {
            return null;
        }
        textHashes.add(setNameTextMapHash);
        textHashes.add(pieceNameTextMapHash);

        CharacterPanelResponse.PanelStat mainStat = null;
        JsonNode rawMainStat = flat.get("reliquaryMainstat");
        if (rawMainStat != null && rawMainStat.isObject()) {
            String mainPropId = textValue(rawMainStat.get("mainPropId"));
            JsonNode mainValue = statValueNode(rawMainStat);
            if (mainPropId != null && mainValue != null && mainValue.isNumber()) {
                mainStat = buildPanelStat(mainPropId, mainValue.asDouble());
            }
        }
        return new ArtifactDraft(
                setId,
                setNameTextMapHash,
                textValue(flat.get("equipType")),
                pieceNameTextMapHash,
                textValue(flat.get("icon")),
                rankLevel,
                Math.max(0, rawLevel - 1),
                mainStat,
                buildStats(flat.get("reliquarySubstats")));
    }

    // 组装装备属性列表
    private static List<CharacterPanelResponse.PanelStat> buildStats(JsonNode statsArray) {
        List<CharacterPanelResponse.PanelStat> stats = new ArrayList<>();
        if (statsArray == null || !statsArray.isArray()) {
            return stats;
        }
        for (JsonNode stat : statsArray) {
            if (stat == null || !stat.isObject()) {
                continue;
            }
            String propType = textValue(stat.get("appendPropId"));
            JsonNode value = statValueNode(stat);
            if (propType != null && value != null && value.isNumber()) {
                stats.add(buildPanelStat(propType, value.asDouble()));
            }
        }
        return stats;
    }

    // 组装单条装备属性
    private static CharacterPanelResponse.PanelStat buildPanelStat(String propType, double value) {
        CharacterPanelResponse.PanelStat stat = new CharacterPanelResponse.PanelStat();
        stat.setPropType(propType);
        stat.setName(FightPropUtil.translateStat(propType));
        stat.setValue(value);
        return stat;
    }

    // 组装面板属性列表
    private static List<CharacterPanelResponse.PanelAttribute> buildAttributes(JsonNode fightPropMap) {
        List<CharacterPanelResponse.PanelAttribute> attributes = new ArrayList<>();
        if (fightPropMap == null || !fightPropMap.isObject()) {
            return attributes;
        }
        for (int propId : PANEL_PROP_IDS) {
            String name = FightPropUtil.translateFightPropId(propId);
            JsonNode value = fightPropMap.get(String.valueOf(propId));
            if (name == null || value == null || !value.isNumber()) {
                continue;
            }
            CharacterPanelResponse.PanelAttribute attribute = new CharacterPanelResponse.PanelAttribute();
            attribute.setPropId(propId);
            attribute.setName(name);
            attribute.setValue(value.asDouble());
            attributes.add(attribute);
        }
        return attributes;
    }

    // 读取属性数值字段，兼容 statValue 与文档中的 propValue
    private static JsonNode statValueNode(JsonNode stat) {
        JsonNode value = stat.get("statValue");
        if (value == null || value.isNull()) {
            value = stat.get("propValue");
        }
        return value;
    }

    // 读取文本或数字节点为文本
    private static String textValue(JsonNode node) {
        if (node == null || node.isNull() || !(node.isTextual() || node.isNumber())) {
            return null;
        }
        return node.asText();
    }

    // 读取数字节点为整数
    private static Integer intValue(JsonNode node) {
        if (node == null || !node.isNumber()) {
            return null;
        }
        return node.asInt();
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

    // 读取账号，账号缺失按会话失效处理
    private Account loadAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return accountRepository.findById(accountId).orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
    }

    // 读取快照 JSON
    private JsonNode readSnapshot(UidSnapshot snapshot) {
        try {
            JsonNode root = jsonMapper.readTree(snapshot.getRawJson());
            if (root == null || !root.isObject()) {
                throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
            }
            return root;
        } catch (JacksonException e) {
            log.error("UID 快照解析异常: snapshotId={}", snapshot.getId(), e);
            throw new BizException(ErrorCode.REFRESH_INTERNAL_ERROR);
        }
    }

    // 技能等级临时数据
    private static final class SkillLevel {

        // 技能 ID
        private final int skillId;

        // 技能等级
        private final int level;

        // 构造技能等级临时数据
        private SkillLevel(int skillId, int level) {
            this.skillId = skillId;
            this.level = level;
        }
    }

    // 战斗天赋临时数据
    private static final class CombatTalentDraft {

        // 技能 ID
        private final int skillId;

        // 技能等级
        private final int level;

        // 技能资料投影
        private final AvatarSkillRepository.AvatarSkillBriefView view;

        // 构造战斗天赋临时数据
        private CombatTalentDraft(int skillId, int level, AvatarSkillRepository.AvatarSkillBriefView view) {
            this.skillId = skillId;
            this.level = level;
            this.view = view;
        }
    }

    // 固有天赋临时数据
    private static final class PassiveTalentDraft {

        // 固有天赋 ID
        private final int proudSkillId;

        // 天赋配置
        private final ProudSkill proudSkill;

        // 构造固有天赋临时数据
        private PassiveTalentDraft(int proudSkillId, ProudSkill proudSkill) {
            this.proudSkillId = proudSkillId;
            this.proudSkill = proudSkill;
        }
    }

    // 命座临时数据
    private static final class ConstellationDraft {

        // 命座 ID
        private final int talentId;

        // 命座配置
        private final AvatarTalent talent;

        // 构造命座临时数据
        private ConstellationDraft(int talentId, AvatarTalent talent) {
            this.talentId = talentId;
            this.talent = talent;
        }
    }

    // 武器临时数据
    private static final class WeaponDraft {

        // 武器 ID
        private final int itemId;

        // 名称文本哈希
        private final String nameTextMapHash;

        // 图标名
        private final String iconName;

        // 稀有度
        private final int rankLevel;

        // 武器等级
        private final int level;

        // 突破等级
        private final Integer promoteLevel;

        // 精炼等级
        private final Integer refinement;

        // 武器属性
        private final List<CharacterPanelResponse.PanelStat> stats;

        // 构造武器临时数据
        private WeaponDraft(
                int itemId,
                String nameTextMapHash,
                String iconName,
                int rankLevel,
                int level,
                Integer promoteLevel,
                Integer refinement,
                List<CharacterPanelResponse.PanelStat> stats) {
            this.itemId = itemId;
            this.nameTextMapHash = nameTextMapHash;
            this.iconName = iconName;
            this.rankLevel = rankLevel;
            this.level = level;
            this.promoteLevel = promoteLevel;
            this.refinement = refinement;
            this.stats = stats;
        }
    }

    // 圣遗物临时数据
    private static final class ArtifactDraft {

        // 套装 ID
        private final int setId;

        // 套装名称文本哈希
        private final String setNameTextMapHash;

        // 部位类型
        private final String equipType;

        // 圣遗物具体名称文本哈希
        private final String pieceNameTextMapHash;

        // 图标名
        private final String iconName;

        // 稀有度
        private final int rankLevel;

        // 显示等级
        private final int level;

        // 主词条
        private final CharacterPanelResponse.PanelStat mainStat;

        // 副词条
        private final List<CharacterPanelResponse.PanelStat> substats;

        // 构造圣遗物临时数据
        private ArtifactDraft(
                int setId,
                String setNameTextMapHash,
                String equipType,
                String pieceNameTextMapHash,
                String iconName,
                int rankLevel,
                int level,
                CharacterPanelResponse.PanelStat mainStat,
                List<CharacterPanelResponse.PanelStat> substats) {
            this.setId = setId;
            this.setNameTextMapHash = setNameTextMapHash;
            this.equipType = equipType;
            this.pieceNameTextMapHash = pieceNameTextMapHash;
            this.iconName = iconName;
            this.rankLevel = rankLevel;
            this.level = level;
            this.mainStat = mainStat;
            this.substats = substats;
        }
    }
}
