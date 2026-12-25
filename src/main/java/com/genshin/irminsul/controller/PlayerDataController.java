package com.genshin.irminsul.controller;

import com.genshin.irminsul.common.Result;
import com.genshin.irminsul.common.SessionAttributes;
import com.genshin.irminsul.dto.account.AccountOverviewResponse;
import com.genshin.irminsul.dto.playerdata.CharacterListResponse;
import com.genshin.irminsul.dto.playerdata.CharacterPanelResponse;
import com.genshin.irminsul.service.PlayerDataService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 个人游戏数据接口 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/account")
public class PlayerDataController {

    // 个人游戏数据业务
    private final PlayerDataService playerDataService;

    /**
     * 手动刷新指定 UID 的数据
     *
     * @param accountId 当前平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 空响应
     */
    @PostMapping("/uids/{uid}/refresh")
    public Result<Void> refresh(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId, @PathVariable String uid) {
        playerDataService.refreshUid(accountId, uid);
        return Result.ok();
    }

    /**
     * 查询指定 UID 的总览
     *
     * @param accountId 当前平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 账号摘要与指定 UID 的玩家信息
     */
    @GetMapping("/uids/{uid}/overview")
    public Result<AccountOverviewResponse> getOverview(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId, @PathVariable String uid) {
        return Result.ok(playerDataService.getOverview(accountId, uid));
    }

    /**
     * 查询指定 UID 的展示柜角色列表
     *
     * @param accountId 当前平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 角色简要列表
     */
    @GetMapping("/uids/{uid}/characters")
    public Result<CharacterListResponse> getCharacters(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId, @PathVariable String uid) {
        return Result.ok(playerDataService.getCharacters(accountId, uid));
    }

    /**
     * 查询指定 UID 的展示柜中指定角色的面板
     *
     * @param accountId 当前平台账号标识
     * @param uid       9 位原神 UID 文本
     * @param avatarId  角色 ID
     * @return 角色面板
     */
    @GetMapping("/uids/{uid}/characters/{avatarId}")
    public Result<CharacterPanelResponse> getCharacterPanel(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId,
            @PathVariable String uid,
            @PathVariable @Positive Integer avatarId) {
        return Result.ok(playerDataService.getCharacterPanel(accountId, uid, avatarId));
    }
}
