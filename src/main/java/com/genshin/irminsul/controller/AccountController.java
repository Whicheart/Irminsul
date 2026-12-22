package com.genshin.irminsul.controller;

import com.genshin.irminsul.common.Result;
import com.genshin.irminsul.common.SessionAttributes;
import com.genshin.irminsul.dto.account.AccountBindRequest;
import com.genshin.irminsul.dto.account.AccountBindResponse;
import com.genshin.irminsul.dto.account.AccountCurrentUidRequest;
import com.genshin.irminsul.dto.account.AccountResponse;
import com.genshin.irminsul.dto.account.AccountSyncCodeResponse;
import com.genshin.irminsul.dto.account.AccountSyncRequest;
import com.genshin.irminsul.dto.account.AccountSyncResponse;
import com.genshin.irminsul.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台账号接口
 *
 * <p>首次绑定 UID 与使用同步码加入账号不要求设备会话，其余接口从 Authorization 请求头识别账号
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/account")
public class AccountController {

    // 平台账号业务
    private final AccountService accountService;

    /**
     * 首次绑定 UID，创建平台账号与设备会话
     *
     * @param request 绑定请求
     * @return 会话令牌、平台账号摘要与本次获取失败文案
     */
    @PostMapping
    public Result<AccountBindResponse> createAccount(@RequestBody AccountBindRequest request) {
        return Result.ok(accountService.createAccountAndBind(request == null ? null : request.getUid()));
    }

    /**
     * 为当前平台账号新增绑定 UID
     *
     * @param accountId 当前平台账号标识
     * @param request   绑定请求
     * @return 绑定后的平台账号摘要与本次获取失败文案
     */
    @PostMapping("/uids")
    public Result<AccountBindResponse> bindUid(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId, @RequestBody AccountBindRequest request) {
        return Result.ok(accountService.bindUid(accountId, request == null ? null : request.getUid()));
    }

    /**
     * 解绑 UID
     *
     * @param accountId 当前平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 空响应
     */
    @DeleteMapping("/uids/{uid}")
    public Result<Void> unbindUid(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId, @PathVariable String uid) {
        accountService.unbindUid(accountId, uid);
        return Result.ok();
    }

    /**
     * 查询当前平台账号摘要
     *
     * @param accountId 当前平台账号标识
     * @return 平台账号摘要
     */
    @GetMapping
    public Result<AccountResponse> getAccount(@RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        return Result.ok(accountService.getAccount(accountId));
    }

    /**
     * 切换当前查看 UID
     *
     * @param accountId 当前平台账号标识
     * @param request   切换请求
     * @return 切换后的平台账号摘要
     */
    @PutMapping("/current-uid")
    public Result<AccountResponse> switchCurrentUid(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId,
            @RequestBody AccountCurrentUidRequest request) {
        return Result.ok(accountService.switchCurrentUid(accountId, request == null ? null : request.getUid()));
    }

    /**
     * 查看当前同步码
     *
     * @param accountId 当前平台账号标识
     * @return 当前同步码
     */
    @GetMapping("/sync-code")
    public Result<AccountSyncCodeResponse> getSyncCode(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        return Result.ok(accountService.getSyncCode(accountId));
    }

    /**
     * 重新生成同步码
     *
     * @param accountId 当前平台账号标识
     * @return 新同步码
     */
    @PostMapping("/sync-code")
    public Result<AccountSyncCodeResponse> regenerateSyncCode(
            @RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        return Result.ok(accountService.regenerateSyncCode(accountId));
    }

    /**
     * 使用同步码为新设备建立会话
     *
     * @param request 同步请求
     * @return 新会话令牌与平台账号摘要
     */
    @PostMapping("/sync")
    public Result<AccountSyncResponse> syncAccount(@RequestBody AccountSyncRequest request) {
        return Result.ok(accountService.syncAccount(request == null ? null : request.getSyncCode()));
    }

    /**
     * 删除当前平台账号
     *
     * @param accountId 当前平台账号标识
     * @return 空响应
     */
    @DeleteMapping
    public Result<Void> deleteAccount(@RequestAttribute(SessionAttributes.ACCOUNT_ID) String accountId) {
        accountService.deleteAccount(accountId);
        return Result.ok();
    }
}
