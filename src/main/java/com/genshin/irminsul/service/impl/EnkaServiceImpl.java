package com.genshin.irminsul.service.impl;

import com.genshin.irminsul.config.EnkaProperties;
import com.genshin.irminsul.dto.enka.EnkaFetchResponse;
import com.genshin.irminsul.dto.enka.EnkaResponse;
import com.genshin.irminsul.entity.playerdata.EnkaFetchState;
import com.genshin.irminsul.repository.playerdata.EnkaFetchStateRepository;
import com.genshin.irminsul.service.EnkaService;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Enka 数据获取业务实现 */
@Service
@RequiredArgsConstructor
public class EnkaServiceImpl implements EnkaService {

    // 同一 UID 的最小获取间隔，单位秒
    private static final long MIN_FETCH_INTERVAL_SECONDS = 60L;

    // Enka 属性类型：角色等级
    private static final String LEVEL_PROP = "4001";

    // 日志
    private static final Logger log = LoggerFactory.getLogger(EnkaServiceImpl.class);

    // Enka 接入配置
    private final EnkaProperties enkaProperties;

    // Enka HTTP 客户端
    private final HttpClient enkaHttpClient;

    // JSON 解析器
    private final JsonMapper jsonMapper;

    // 按 UID 维护的获取状态仓储
    private final EnkaFetchStateRepository enkaFetchStateRepository;

    /**
     * 按 UID 获取一次 Enka 数据
     *
     * @param uid 9 位原神 UID
     * @return 获取结果分类及完整成功时的原始响应
     */
    @Override
    public EnkaFetchResponse fetch(Integer uid) {
        if (!tryReserve(uid)) {
            return new EnkaFetchResponse(EnkaFetchResponse.Status.RATE_LIMITED, null);
        }

        HttpRequest request = HttpRequest.newBuilder(buildUri(uid))
                .timeout(enkaProperties.getRequestTimeout())
                .header(HttpHeaders.USER_AGENT, enkaProperties.getUserAgent())
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = enkaHttpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Enka 请求被中断: uid={}", uid, e);
            return enkaFailure();
        } catch (IOException e) {
            log.warn("Enka 请求失败: uid={}", uid, e);
            return enkaFailure();
        }

        int status = response.statusCode();
        String body = response.body();
        if (status == 200) {
            return handleSuccess(uid, body);
        }

        EnkaFetchResponse.Status resultStatus = classifyFailureStatus(status, body);
        log.warn("Enka 请求返回异常状态: uid={}, status={}, code={}", uid, status, extractErrorCode(body));
        return new EnkaFetchResponse(resultStatus, null);
    }

    // 占用该 UID 的本次获取资格，已到允许时间且没有并发占用时返回 true
    private boolean tryReserve(Integer uid) {
        Instant now = Instant.now();
        Instant nextAllowedAt = now.plusSeconds(MIN_FETCH_INTERVAL_SECONDS);
        Optional<EnkaFetchState> existing = enkaFetchStateRepository.findByUid(uid);
        if (existing.isPresent()) {
            return enkaFetchStateRepository.reserveIfDue(uid, now, now, nextAllowedAt) > 0;
        }

        EnkaFetchState state = new EnkaFetchState();
        state.setId(UUID.randomUUID().toString());
        state.setUid(uid);
        state.setLastAttemptAt(now);
        state.setNextAllowedAt(nextAllowedAt);
        try {
            enkaFetchStateRepository.save(state);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    // 构造 UID 请求地址
    private URI buildUri(Integer uid) {
        String baseUrl = enkaProperties.getBaseUrl();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return URI.create(baseUrl + "/" + uid + "/");
    }

    // 处理 HTTP 200 响应：先判断用户侧没有展示柜角色，再校验固定字段
    private EnkaFetchResponse handleSuccess(Integer uid, String body) {
        JsonNode root;
        try {
            root = jsonMapper.readTree(body);
        } catch (JacksonException e) {
            log.warn("Enka 响应无法解析: uid={}", uid, e);
            return enkaFailure();
        }
        if (root == null || !root.isObject()) {
            log.warn("Enka 响应根节点不是对象: uid={}", uid);
            return enkaFailure();
        }

        JsonNode avatars = root.get("avatarInfoList");
        if (avatars == null || avatars.isNull()) {
            return new EnkaFetchResponse(EnkaFetchResponse.Status.USER_SIDE, null);
        }
        if (!avatars.isArray()) {
            log.warn("Enka 响应的 avatarInfoList 不是数组: uid={}", uid);
            return enkaFailure();
        }
        if (avatars.isEmpty()) {
            return new EnkaFetchResponse(EnkaFetchResponse.Status.USER_SIDE, null);
        }
        if (!isCompleteResponse(root, avatars)) {
            log.warn("Enka 响应缺少固定字段: uid={}", uid);
            return enkaFailure();
        }

        long ttl = root.get("ttl").asLong();
        boolean profileUnavailable = root.has("profileUnavailable")
                && !root.get("profileUnavailable").isNull()
                && root.get("profileUnavailable").asBoolean();
        EnkaResponse data = new EnkaResponse(
                body, root, root.get("uid").asText(), root.get("region").asText(), ttl, profileUnavailable);
        updateFetchStateAfterSuccess(uid, ttl);
        return new EnkaFetchResponse(EnkaFetchResponse.Status.SUCCESS, data);
    }

    // 依据本次响应 ttl 延长下一次可获取时间
    private void updateFetchStateAfterSuccess(Integer uid, long ttl) {
        enkaFetchStateRepository.findByUid(uid).ifPresent(state -> {
            long interval = Math.max(MIN_FETCH_INTERVAL_SECONDS, ttl);
            state.setNextAllowedAt(Instant.now().plusSeconds(interval));
            state.setLastTtlSeconds(ttl);
            enkaFetchStateRepository.save(state);
        });
    }

    // 根据非 200 响应判定失败分类
    private EnkaFetchResponse.Status classifyFailureStatus(int status, String body) {
        if (status == 400) {
            return EnkaFetchResponse.Status.INVALID_UID;
        }
        if (status == 404) {
            String code = extractErrorCode(body);
            if ("not_found".equals(code)) {
                return EnkaFetchResponse.Status.UID_NOT_FOUND;
            }
            if ("profile_unavailable".equals(code)) {
                return EnkaFetchResponse.Status.USER_SIDE;
            }
            return EnkaFetchResponse.Status.ENKA_FAILURE;
        }
        if (status == 429 || status == 424 || status == 500 || status == 503 || status == 504) {
            return EnkaFetchResponse.Status.ENKA_FAILURE;
        }
        return EnkaFetchResponse.Status.ENKA_FAILURE;
    }

    // 从错误响应中读取业务码，无法解析时返回 null
    private String extractErrorCode(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode node = jsonMapper.readTree(body);
            JsonNode code = node == null ? null : node.get("code");
            return code != null && code.isTextual() ? code.asText() : null;
        } catch (JacksonException e) {
            log.debug("Enka 错误响应解析失败", e);
            return null;
        }
    }

    // 构造 Enka 侧失败结果
    private static EnkaFetchResponse enkaFailure() {
        return new EnkaFetchResponse(EnkaFetchResponse.Status.ENKA_FAILURE, null);
    }

    // 校验完整成功响应中的固定字段
    static boolean isCompleteResponse(JsonNode root, JsonNode avatars) {
        if (!isTextOrNumber(root.get("uid")) || !isText(root.get("region")) || !isNumber(root.get("ttl"))) {
            return false;
        }
        JsonNode profileUnavailable = root.get("profileUnavailable");
        if (profileUnavailable != null && !profileUnavailable.isNull() && !profileUnavailable.isBoolean()) {
            return false;
        }
        if (!isValidPlayerInfo(root.get("playerInfo"))) {
            return false;
        }
        for (JsonNode avatar : avatars) {
            if (!isValidAvatar(avatar)) {
                return false;
            }
        }
        return true;
    }

    // 校验玩家信息固定字段
    private static boolean isValidPlayerInfo(JsonNode playerInfo) {
        if (playerInfo == null || !playerInfo.isObject()) {
            return false;
        }
        // 官方文档写作 namecardId，官方案例返回 nameCardId，两者均接受
        boolean hasNameCardId = isNumber(playerInfo.get("namecardId")) || isNumber(playerInfo.get("nameCardId"));
        JsonNode level = playerInfo.get("level");
        boolean validLevel = level == null || level.isNull() || isNumber(level);
        return isText(playerInfo.get("nickname"))
                && validLevel
                && isText(playerInfo.get("signature"))
                && isNumber(playerInfo.get("worldLevel"))
                && hasNameCardId
                && isNumber(playerInfo.get("finishAchievementNum"))
                && isValidShowAvatarList(playerInfo.get("showAvatarInfoList"))
                && isValidNumberArray(playerInfo.get("showNameCardIdList"))
                && isValidProfilePicture(playerInfo.get("profilePicture"))
                && isOptionalNumber(playerInfo, "towerFloorIndex")
                && isOptionalNumber(playerInfo, "towerLevelIndex");
    }

    // 校验展示柜角色简要信息列表
    private static boolean isValidShowAvatarList(JsonNode list) {
        if (list == null || !list.isArray()) {
            return false;
        }
        for (JsonNode item : list) {
            if (item == null || !item.isObject() || !isNumber(item.get("avatarId")) || !isNumber(item.get("level"))) {
                return false;
            }
            JsonNode costumeId = item.get("costumeId");
            if (costumeId != null && !costumeId.isNull() && !costumeId.isNumber()) {
                return false;
            }
        }
        return true;
    }

    // 校验名片 ID 列表
    private static boolean isValidNumberArray(JsonNode list) {
        if (list == null || !list.isArray()) {
            return false;
        }
        for (JsonNode item : list) {
            if (item == null || !item.isNumber()) {
                return false;
            }
        }
        return true;
    }

    // 校验玩家头像信息
    private static boolean isValidProfilePicture(JsonNode picture) {
        // 官方文档写作 profilePicture.avatarId，较新的官方案例返回 profilePicture.id，两者均接受
        return picture != null
                && picture.isObject()
                && (isNumber(picture.get("avatarId")) || isNumber(picture.get("id")));
    }

    // 校验角色条目固定字段
    private static boolean isValidAvatar(JsonNode avatar) {
        if (avatar == null || !avatar.isObject()) {
            return false;
        }
        if (!isNumber(avatar.get("avatarId"))
                || !isValidPropMap(avatar.get("propMap"))
                || !isValidNumberMap(avatar.get("fightPropMap"))
                || !isNumber(avatar.get("skillDepotId"))
                || !isValidNumberArray(avatar.get("inherentProudSkillList"))
                || !isValidNumberMap(avatar.get("skillLevelMap"))
                || !isValidEquipList(avatar.get("equipList"))
                || !isValidFetterInfo(avatar.get("fetterInfo"))) {
            return false;
        }
        JsonNode talentIdList = avatar.get("talentIdList");
        if (talentIdList != null && !talentIdList.isNull() && !isValidNumberArray(talentIdList)) {
            return false;
        }
        JsonNode extraLevelMap = avatar.get("proudSkillExtraLevelMap");
        if (extraLevelMap != null && !extraLevelMap.isNull() && !isValidNumberMap(extraLevelMap)) {
            return false;
        }
        return true;
    }

    // 校验属性表包含等级条目
    private static boolean isValidPropMap(JsonNode propMap) {
        if (propMap == null || !propMap.isObject()) {
            return false;
        }
        JsonNode levelProp = propMap.get(LEVEL_PROP);
        if (levelProp == null || !levelProp.isObject()) {
            return false;
        }
        return isTextOrNumber(levelProp.get("val")) || isTextOrNumber(levelProp.get("ival"));
    }

    // 校验值全部为数字的映射表
    private static boolean isValidNumberMap(JsonNode map) {
        if (map == null || !map.isObject()) {
            return false;
        }
        for (var entry : map.properties()) {
            if (entry.getValue() == null || !entry.getValue().isNumber()) {
                return false;
            }
        }
        return true;
    }

    // 校验角色装备列表
    private static boolean isValidEquipList(JsonNode equipList) {
        if (equipList == null || !equipList.isArray()) {
            return false;
        }
        for (JsonNode equip : equipList) {
            if (!isValidEquip(equip)) {
                return false;
            }
        }
        return true;
    }

    // 校验单件装备固定字段
    private static boolean isValidEquip(JsonNode equip) {
        if (equip == null || !equip.isObject() || !isNumber(equip.get("itemId"))) {
            return false;
        }
        JsonNode flat = equip.get("flat");
        if (flat == null
                || !flat.isObject()
                || !isTextOrNumber(flat.get("nameTextMapHash"))
                || !isNumber(flat.get("rankLevel"))
                || !isText(flat.get("icon"))
                || !isText(flat.get("itemType"))) {
            return false;
        }
        String itemType = flat.get("itemType").asText();
        if ("ITEM_WEAPON".equals(itemType)) {
            JsonNode weapon = equip.get("weapon");
            return weapon != null
                    && weapon.isObject()
                    && isNumber(weapon.get("level"))
                    && isValidStatList(flat.get("weaponStats"));
        }
        if ("ITEM_RELIQUARY".equals(itemType)) {
            JsonNode reliquary = equip.get("reliquary");
            return reliquary != null
                    && reliquary.isObject()
                    && isNumber(reliquary.get("level"))
                    && isText(flat.get("equipType"))
                    && isTextOrNumber(flat.get("setNameTextMapHash"))
                    && isNumber(flat.get("setId"))
                    && isValidMainStat(flat.get("reliquaryMainstat"))
                    && isValidOptionalStatList(flat.get("reliquarySubstats"));
        }
        return true;
    }

    // 校验主词条
    private static boolean isValidMainStat(JsonNode mainStat) {
        if (mainStat == null || !mainStat.isObject() || !isText(mainStat.get("mainPropId"))) {
            return false;
        }
        return isNumber(statValueNode(mainStat));
    }

    // 校验必要的属性列表
    private static boolean isValidStatList(JsonNode stats) {
        if (stats == null || !stats.isArray()) {
            return false;
        }
        return hasValidStatItems(stats);
    }

    // 校验可缺省的属性列表
    private static boolean isValidOptionalStatList(JsonNode stats) {
        if (stats == null || stats.isNull()) {
            return true;
        }
        if (!stats.isArray()) {
            return false;
        }
        return hasValidStatItems(stats);
    }

    // 校验属性列表中的每一项
    private static boolean hasValidStatItems(JsonNode stats) {
        for (JsonNode stat : stats) {
            if (stat == null
                    || !stat.isObject()
                    || !isText(stat.get("appendPropId"))
                    || !isNumber(statValueNode(stat))) {
                return false;
            }
        }
        return true;
    }

    // 读取属性数值字段，兼容 statValue 与文档中的 propValue
    private static JsonNode statValueNode(JsonNode stat) {
        JsonNode value = stat.get("statValue");
        if (value == null || value.isNull()) {
            value = stat.get("propValue");
        }
        return value;
    }

    // 校验角色好感度信息
    private static boolean isValidFetterInfo(JsonNode fetterInfo) {
        return fetterInfo != null && fetterInfo.isObject() && isNumber(fetterInfo.get("expLevel"));
    }

    // 校验可选数字字段
    private static boolean isOptionalNumber(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        return node == null || node.isNull() || node.isNumber();
    }

    // 校验节点为文本
    private static boolean isText(JsonNode node) {
        return node != null && node.isTextual();
    }

    // 校验节点为数字
    private static boolean isNumber(JsonNode node) {
        return node != null && node.isNumber();
    }

    // 校验节点为文本或数字
    private static boolean isTextOrNumber(JsonNode node) {
        return node != null && (node.isTextual() || node.isNumber());
    }
}
