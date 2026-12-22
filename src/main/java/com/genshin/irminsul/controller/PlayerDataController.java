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
     * 手动刷新当前查看 UID 的数据
     *
     * @param accountId 当前平台账号标识
     * @return 空响应
     */
    @PostMapping("/refresh")
    public Result<Void> refresh(@RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        playerDataService.refreshCurrentUid(accountId);
        return Result.ok();
    }

    /**
     * 查询账号总览
     *
     * @param accountId 当前平台账号标识
     * @return 账号摘要与当前查看 UID 的玩家信息
     */
    @GetMapping("/overview")
    public Result<AccountOverviewResponse> getOverview(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        return Result.ok(playerDataService.getOverview(accountId));
    }

    /**
     * 查询当前展示柜角色列表
     *
     * @param accountId 当前平台账号标识
     * @return 角色简要列表
     */
    @GetMapping("/characters")
    public Result<CharacterListResponse> getCharacters(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        return Result.ok(playerDataService.getCharacters(accountId));
    }

    /**
     * 查询当前展示柜中指定角色的面板
     *
     * @param accountId 当前平台账号标识
     * @param avatarId  角色 ID
     * @return 角色面板
     */
    @GetMapping("/characters/{avatarId}")
    public Result<CharacterPanelResponse> getCharacterPanel(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId,
            @PathVariable @Positive Integer avatarId) {
        return Result.ok(playerDataService.getCharacterPanel(accountId, avatarId));
    }
}
