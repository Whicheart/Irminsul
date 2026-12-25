package com.genshin.irminsul.controller;

import com.genshin.irminsul.common.Result;
import com.genshin.irminsul.common.SessionAttributes;
import com.genshin.irminsul.dto.artifact.BackpackArtifactListResponse;
import com.genshin.irminsul.service.ArtifactBackpackService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 指定 UID 的圣遗物背包接口
 *
 * <p>列表接口按路径中的 UID 查询，并支持套装、稀有度与部位三类筛选条件
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/account/uids/{uid}/artifacts")
public class ArtifactBackpackController {

    // 圣遗物背包业务
    private final ArtifactBackpackService artifactBackpackService;

    /**
     * 查询指定 UID 的圣遗物背包
     *
     * @param accountId  当前平台账号标识
     * @param uid        9 位原神 UID 文本
     * @param setIds     套装筛选，可选
     * @param ranks      稀有度筛选，可选
     * @param equipTypes 部位类型筛选，可选
     * @return 圣遗物卡片与套装件数
     */
    @GetMapping
    public Result<BackpackArtifactListResponse> getArtifacts(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId,
            @PathVariable String uid,
            @RequestParam(required = false) List<Integer> setIds,
            @RequestParam(required = false) List<Integer> ranks,
            @RequestParam(required = false) List<String> equipTypes) {
        return Result.ok(artifactBackpackService.getArtifacts(accountId, uid, setIds, ranks, equipTypes));
    }

    /**
     * 删除指定 UID 背包中的一件圣遗物
     *
     * @param accountId  当前平台账号标识
     * @param uid        9 位原神 UID 文本
     * @param artifactId 背包条目标识
     * @return 空响应
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteArtifact(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId,
            @PathVariable String uid,
            @PathVariable("id") String artifactId) {
        artifactBackpackService.deleteArtifact(accountId, uid, artifactId);
        return Result.ok();
    }
}
