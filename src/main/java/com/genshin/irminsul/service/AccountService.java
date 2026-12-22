package com.genshin.irminsul.service;

import com.genshin.irminsul.dto.account.AccountBindResponse;
import com.genshin.irminsul.dto.account.AccountResponse;
import com.genshin.irminsul.dto.account.AccountSyncCodeResponse;
import com.genshin.irminsul.dto.account.AccountSyncResponse;

/** 平台账号业务 */
public interface AccountService {

    /**
     * 首次绑定 UID：获取数据后创建平台账号和设备会话
     *
     * @param uid 9 位原神 UID 文本
     * @return 会话令牌、平台账号摘要与本次获取失败文案
     */
    AccountBindResponse createAccountAndBind(String uid);

    /**
     * 为已有平台账号新增绑定 UID
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 绑定后的平台账号摘要与本次获取失败文案
     */
    AccountBindResponse bindUid(String accountId, String uid);

    /**
     * 解绑 UID，并删除该 UID 的数据快照与圣遗物背包
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     */
    void unbindUid(String accountId, String uid);

    /**
     * 查询平台账号摘要
     *
     * @param accountId 平台账号标识
     * @return 平台账号摘要
     */
    AccountResponse getAccount(String accountId);

    /**
     * 切换当前查看 UID
     *
     * @param accountId 平台账号标识
     * @param uid       已绑定的 9 位原神 UID 文本
     * @return 切换后的平台账号摘要
     */
    AccountResponse switchCurrentUid(String accountId, String uid);

    /**
     * 查看当前同步码
     *
     * @param accountId 平台账号标识
     * @return 当前同步码
     */
    AccountSyncCodeResponse getSyncCode(String accountId);

    /**
     * 重新生成同步码，旧同步码立即失效
     *
     * @param accountId 平台账号标识
     * @return 新同步码
     */
    AccountSyncCodeResponse regenerateSyncCode(String accountId);

    /**
     * 使用同步码为新设备建立会话
     *
     * @param syncCode 同步码
     * @return 新会话令牌与平台账号摘要
     */
    AccountSyncResponse syncAccount(String syncCode);

    /**
     * 删除平台账号及其全部会话、UID 数据与圣遗物背包
     *
     * @param accountId 平台账号标识
     */
    void deleteAccount(String accountId);

    /**
     * 校验 Authorization 中的设备会话令牌
     *
     * @param authorization Authorization 请求头值
     * @return 会话对应的平台账号摘要
     */
    AccountResponse authenticate(String authorization);
}
