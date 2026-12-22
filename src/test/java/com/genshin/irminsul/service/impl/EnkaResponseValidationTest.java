package com.genshin.irminsul.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Enka 响应固定字段校验测试 */
class EnkaResponseValidationTest {

    // 测试用 JSON 解析器
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    // 读取仓库中的官方样例
    private static JsonNode loadSample(String fileName) throws Exception {
        return MAPPER.readTree(Files.readString(Path.of("docs", "Enka", fileName)));
    }

    // 调用完整响应字段校验
    private static boolean isComplete(JsonNode root) {
        return EnkaServiceImpl.isCompleteResponse(root, root.get("avatarInfoList"));
    }

    /**
     * 官方样例应通过固定字段校验
     */
    @Test
    void officialSampleIsComplete() throws Exception {
        assertTrue(isComplete(loadSample("Enka案例-官方案例.json")));
    }

    /**
     * 第二份官方样例中的 profilePicture.id 写法应兼容通过
     */
    @Test
    void secondOfficialSampleIsComplete() throws Exception {
        assertTrue(isComplete(loadSample("Enka案例-229224756.json")));
    }

    /**
     * 官方文档的 namecardId 写法应兼容通过
     */
    @Test
    void documentedNamecardIdIsAccepted() throws Exception {
        JsonNode root = loadSample("Enka案例-官方案例.json");
        ObjectNode playerInfo = (ObjectNode) root.get("playerInfo");
        JsonNode nameCardId = playerInfo.remove("nameCardId");
        playerInfo.set("namecardId", nameCardId);
        assertTrue(isComplete(root));
    }

    /**
     * 角色固定字段缺失时校验不通过
     */
    @Test
    void missingAvatarFixedFieldIsIncomplete() throws Exception {
        JsonNode root = loadSample("Enka案例-官方案例.json");
        ((ObjectNode) root.get("avatarInfoList").get(0)).remove("skillDepotId");
        assertFalse(isComplete(root));
    }

    /**
     * 玩家固定字段缺失时校验不通过
     */
    @Test
    void missingPlayerFixedFieldIsIncomplete() throws Exception {
        JsonNode root = loadSample("Enka案例-官方案例.json");
        ((ObjectNode) root.get("playerInfo")).remove("signature");
        assertFalse(isComplete(root));
    }

    /**
     * profileUnavailable 不是布尔值时校验不通过
     */
    @Test
    void invalidProfileUnavailableTypeIsIncomplete() throws Exception {
        JsonNode root = loadSample("Enka案例-官方案例.json");
        ((ObjectNode) root).put("profileUnavailable", "yes");
        assertFalse(isComplete(root));
    }
}
