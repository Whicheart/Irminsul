package com.genshin.irminsul.service.impl;

import com.genshin.irminsul.common.BizException;
import com.genshin.irminsul.common.ErrorCode;
import com.genshin.irminsul.dto.account.AccountBindResponse;
import com.genshin.irminsul.dto.account.AccountResponse;
import com.genshin.irminsul.dto.account.AccountSyncCodeResponse;
import com.genshin.irminsul.dto.account.AccountSyncResponse;
import com.genshin.irminsul.dto.enka.EnkaFetchResponse;
import com.genshin.irminsul.entity.account.Account;
import com.genshin.irminsul.entity.account.AccountSession;
import com.genshin.irminsul.entity.playerdata.UidSnapshot;
import com.genshin.irminsul.repository.account.AccountRepository;
import com.genshin.irminsul.repository.account.AccountSessionRepository;
import com.genshin.irminsul.repository.playerdata.UidSnapshotRepository;
import com.genshin.irminsul.service.AccountService;
import com.genshin.irminsul.service.ArtifactBackpackService;
import com.genshin.irminsul.service.EnkaService;
import com.genshin.irminsul.service.PlayerDataSnapshotService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** 平台账号业务实现 */
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    // 单个账号最多绑定的 UID 数量
    private static final int MAX_BOUND_UIDS = 5;

    // 9 位数字 UID 校验规则
    private static final Pattern UID_PATTERN = Pattern.compile("[0-9]{9}");

    // Bearer 令牌前缀
    private static final String BEARER_PREFIX = "Bearer ";

    // 同步码长度，取 UUID 十六进制文本前 20 位
    private static final int SYNC_CODE_LENGTH = 20;

    // 日志
    private static final Logger log = LoggerFactory.getLogger(AccountServiceImpl.class);

    // 平台账号仓储
    private final AccountRepository accountRepository;

    // 设备会话仓储
    private final AccountSessionRepository accountSessionRepository;

    // UID 数据快照仓储
    private final UidSnapshotRepository uidSnapshotRepository;

    // Enka 数据获取业务
    private final EnkaService enkaService;

    // 圣遗物背包业务
    private final ArtifactBackpackService artifactBackpackService;

    // 个人游戏数据快照保存业务
    private final PlayerDataSnapshotService playerDataSnapshotService;

    /**
     * 首次绑定 UID：获取数据后创建平台账号和设备会话
     *
     * @param uid 9 位原神 UID 文本
     * @return 会话令牌、平台账号摘要与本次获取失败文案
     */
    @Override
    public AccountBindResponse createAccountAndBind(String uid) {
        int parsedUid = parseUid(uid);
        EnkaFetchResponse fetch = fetchSafely(parsedUid, null);
        if (fetch.getStatus() == EnkaFetchResponse.Status.UID_NOT_FOUND) {
            throw new BizException(ErrorCode.UID_NOT_FOUND);
        }
        if (fetch.getStatus() == EnkaFetchResponse.Status.INVALID_UID) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }

        Account account = new Account();
        account.setId(UUID.randomUUID().toString());
        account.setSyncCode(generateSyncCode());
        account.setBoundUids(new ArrayList<>(List.of(parsedUid)));
        account.setCurrentUid(parsedUid);
        account.setCreatedAt(Instant.now());
        accountRepository.save(account);
        String sessionToken = createSession(account.getId());

        String fetchMessage = storeBindFetchResult(account.getId(), parsedUid, fetch);
        AccountBindResponse response = new AccountBindResponse();
        response.setSessionToken(sessionToken);
        response.setAccount(toAccountResponse(account));
        response.setFetchMessage(fetchMessage);
        return response;
    }

    /**
     * 为已有平台账号新增绑定 UID
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     * @return 绑定后的平台账号摘要与本次获取失败文案
     */
    @Override
    public AccountBindResponse bindUid(String accountId, String uid) {
        int parsedUid = parseUid(uid);
        Account account = loadAccount(accountId);
        List<Integer> boundUids = account.getBoundUids() == null ? List.of() : account.getBoundUids();
        if (boundUids.contains(parsedUid)) {
            throw new BizException(ErrorCode.UID_ALREADY_BOUND);
        }
        if (boundUids.size() >= MAX_BOUND_UIDS) {
            throw new BizException(ErrorCode.UID_LIMIT_REACHED);
        }

        EnkaFetchResponse fetch = fetchSafely(parsedUid, accountId);
        if (fetch.getStatus() == EnkaFetchResponse.Status.UID_NOT_FOUND) {
            throw new BizException(ErrorCode.UID_NOT_FOUND);
        }
        if (fetch.getStatus() == EnkaFetchResponse.Status.INVALID_UID) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }

        long added = accountRepository.addBoundUidIfAbsent(accountId, parsedUid);
        if (added == 0) {
            Account latest = loadAccount(accountId);
            List<Integer> latestBoundUids = latest.getBoundUids() == null ? List.of() : latest.getBoundUids();
            if (latestBoundUids.contains(parsedUid)) {
                throw new BizException(ErrorCode.UID_ALREADY_BOUND);
            }
            if (latestBoundUids.size() >= MAX_BOUND_UIDS) {
                throw new BizException(ErrorCode.UID_LIMIT_REACHED);
            }
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        ensureCurrentUid(accountId);
        String fetchMessage = storeBindFetchResult(accountId, parsedUid, fetch);
        AccountBindResponse response = new AccountBindResponse();
        response.setAccount(toAccountResponse(loadAccount(accountId)));
        response.setFetchMessage(fetchMessage);
        return response;
    }

    /**
     * 解绑 UID，并删除该 UID 的数据快照与圣遗物背包
     *
     * @param accountId 平台账号标识
     * @param uid       9 位原神 UID 文本
     */
    @Override
    public void unbindUid(String accountId, String uid) {
        int parsedUid = parseUid(uid);
        Account account = loadAccount(accountId);
        List<Integer> boundUids = account.getBoundUids() == null ? List.of() : account.getBoundUids();
        if (!boundUids.contains(parsedUid)) {
            throw new BizException(ErrorCode.UID_NOT_BOUND);
        }
        long removed = accountRepository.removeBoundUid(accountId, parsedUid);
        if (removed == 0) {
            throw new BizException(ErrorCode.UID_NOT_BOUND);
        }

        Account latest = loadAccount(accountId);
        if (Integer.valueOf(parsedUid).equals(latest.getCurrentUid())) {
            List<Integer> remaining = latest.getBoundUids() == null ? List.of() : latest.getBoundUids();
            Integer newCurrentUid = remaining.isEmpty() ? null : remaining.get(0);
            accountRepository.replaceCurrentUidIfMatches(accountId, parsedUid, newCurrentUid);
        }
        uidSnapshotRepository.deleteByAccountIdAndUid(accountId, parsedUid);
        artifactBackpackService.deleteByUid(accountId, parsedUid);
    }

    /**
     * 查询平台账号摘要
     *
     * @param accountId 平台账号标识
     * @return 平台账号摘要
     */
    @Override
    public AccountResponse getAccount(String accountId) {
        return toAccountResponse(loadAccount(accountId));
    }

    /**
     * 切换当前查看 UID
     *
     * @param accountId 平台账号标识
     * @param uid       已绑定的 9 位原神 UID 文本
     * @return 切换后的平台账号摘要
     */
    @Override
    public AccountResponse switchCurrentUid(String accountId, String uid) {
        int parsedUid = parseUid(uid);
        Account account = loadAccount(accountId);
        List<Integer> boundUids = account.getBoundUids() == null ? List.of() : account.getBoundUids();
        if (!boundUids.contains(parsedUid)) {
            throw new BizException(ErrorCode.UID_NOT_BOUND);
        }
        long updated = accountRepository.setCurrentUidIfBound(accountId, parsedUid);
        if (updated == 0) {
            Account latest = loadAccount(accountId);
            if (!Integer.valueOf(parsedUid).equals(latest.getCurrentUid())) {
                throw new BizException(ErrorCode.UID_NOT_BOUND);
            }
            return toAccountResponse(latest);
        }
        return toAccountResponse(loadAccount(accountId));
    }

    /**
     * 查看当前同步码
     *
     * @param accountId 平台账号标识
     * @return 当前同步码
     */
    @Override
    public AccountSyncCodeResponse getSyncCode(String accountId) {
        Account account = loadAccount(accountId);
        AccountSyncCodeResponse response = new AccountSyncCodeResponse();
        response.setSyncCode(account.getSyncCode());
        return response;
    }

    /**
     * 重新生成同步码，旧同步码立即失效
     *
     * @param accountId 平台账号标识
     * @return 新同步码
     */
    @Override
    public AccountSyncCodeResponse regenerateSyncCode(String accountId) {
        loadAccount(accountId);
        String syncCode = generateSyncCode();
        if (accountRepository.updateSyncCode(accountId, syncCode) == 0) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        AccountSyncCodeResponse response = new AccountSyncCodeResponse();
        response.setSyncCode(syncCode);
        return response;
    }

    /**
     * 使用同步码为新设备建立会话
     *
     * @param syncCode 同步码
     * @return 新会话令牌与平台账号摘要
     */
    @Override
    public AccountSyncResponse syncAccount(String syncCode) {
        if (syncCode == null || syncCode.isBlank()) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }
        String trimmedSyncCode = syncCode.trim();
        Account account = accountRepository
                .findBySyncCode(trimmedSyncCode)
                .orElseThrow(() -> new BizException(ErrorCode.SYNC_CODE_INVALID));
        AccountSyncResponse response = new AccountSyncResponse();
        response.setSessionToken(createSession(account.getId()));
        response.setAccount(toAccountResponse(account));
        return response;
    }

    /**
     * 删除平台账号及其全部会话、UID 数据与圣遗物背包
     *
     * @param accountId 平台账号标识
     */
    @Override
    public void deleteAccount(String accountId) {
        Account account = loadAccount(accountId);
        accountSessionRepository.deleteByAccountId(account.getId());
        uidSnapshotRepository.deleteByAccountId(account.getId());
        artifactBackpackService.deleteByAccount(account.getId());
        accountRepository.deleteById(account.getId());
    }

    /**
     * 校验 Authorization 中的设备会话令牌
     *
     * @param authorization Authorization 请求头值
     * @return 会话对应的平台账号摘要
     */
    @Override
    public AccountResponse authenticate(String authorization) {
        if (authorization == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        String header = authorization.trim();
        if (header.length() <= BEARER_PREFIX.length()
                || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        AccountSession session = accountSessionRepository
                .findByTokenHash(hashToken(token))
                .orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
        Account account = accountRepository
                .findById(session.getAccountId())
                .orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
        return toAccountResponse(account);
    }

    // 读取账号；调用方均来自已认证请求，账号缺失按会话失效处理
    private Account loadAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return accountRepository.findById(accountId).orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
    }

    // 校验并解析 9 位数字 UID
    static int parseUid(String uid) {
        if (uid == null) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }
        String trimmedUid = uid.trim();
        if (!UID_PATTERN.matcher(trimmedUid).matches()) {
            throw new BizException(ErrorCode.INVALID_PARAMETER);
        }
        return Integer.parseInt(trimmedUid);
    }

    // 生成同步码
    private static String generateSyncCode() {
        return UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, SYNC_CODE_LENGTH)
                .toUpperCase(Locale.ROOT);
    }

    // 创建新设备会话并返回明文令牌
    private String createSession(String accountId) {
        String token = UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");
        AccountSession session = new AccountSession();
        session.setId(UUID.randomUUID().toString());
        session.setAccountId(accountId);
        session.setTokenHash(hashToken(token));
        session.setCreatedAt(Instant.now());
        accountSessionRepository.save(session);
        return token;
    }

    // 计算设备会话令牌的 SHA-256 哈希
    private static String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    // 调用 Enka 获取，并把本服务内部异常转换为内部失败分类
    private EnkaFetchResponse fetchSafely(Integer uid, String accountId) {
        try {
            return enkaService.fetch(uid);
        } catch (RuntimeException e) {
            log.error("获取 UID 数据异常: accountId={}, uid={}", accountId, uid, e);
            return new EnkaFetchResponse(EnkaFetchResponse.Status.INTERNAL_ERROR, null);
        }
    }

    // 保存绑定自动获取数据，并返回需要展示给用户的获取失败文案
    private String storeBindFetchResult(String accountId, Integer uid, EnkaFetchResponse fetch) {
        if (fetch.getStatus() != EnkaFetchResponse.Status.SUCCESS) {
            return bindFailureMessage(fetch.getStatus());
        }
        try {
            playerDataSnapshotService.saveSuccessfulFetch(accountId, uid, fetch.getResponse());
            return null;
        } catch (RuntimeException e) {
            log.error("绑定后保存获取数据失败: accountId={}, uid={}", accountId, uid, e);
            return ErrorCode.REFRESH_INTERNAL_ERROR.getMessage();
        }
    }

    // 把绑定自动获取结果中的失败分类转换为提示文案
    private static String bindFailureMessage(EnkaFetchResponse.Status status) {
        if (status == null) {
            return ErrorCode.REFRESH_INTERNAL_ERROR.getMessage();
        }
        return switch (status) {
            case RATE_LIMITED -> ErrorCode.REFRESH_TOO_FREQUENT.getMessage();
            case USER_SIDE -> ErrorCode.SHOWCASE_UNAVAILABLE.getMessage();
            case ENKA_FAILURE -> ErrorCode.ENKA_UNAVAILABLE.getMessage();
            case INTERNAL_ERROR -> ErrorCode.REFRESH_INTERNAL_ERROR.getMessage();
            default -> ErrorCode.REFRESH_INTERNAL_ERROR.getMessage();
        };
    }

    // 账号当前查看 UID 为空且已有绑定时，把最早绑定的 UID 设为当前查看 UID
    private void ensureCurrentUid(String accountId) {
        Account account = loadAccount(accountId);
        List<Integer> boundUids = account.getBoundUids() == null ? List.of() : account.getBoundUids();
        if (account.getCurrentUid() == null && !boundUids.isEmpty()) {
            accountRepository.initializeCurrentUidIfAbsent(accountId, boundUids.get(0));
        }
    }

    // 把账号实体组装为摘要 DTO
    private AccountResponse toAccountResponse(Account account) {
        Map<Integer, String> nicknames = new HashMap<>();
        for (UidSnapshot snapshot : uidSnapshotRepository.findByAccountId(account.getId())) {
            nicknames.put(snapshot.getUid(), snapshot.getNickname());
        }
        List<Integer> boundUids = account.getBoundUids() == null ? List.of() : account.getBoundUids();
        Integer defaultUid = boundUids.isEmpty() ? null : boundUids.get(0);
        Integer currentUid = account.getCurrentUid();

        AccountResponse response = new AccountResponse();
        response.setAccountId(account.getId());
        response.setDefaultUid(defaultUid);
        response.setDefaultUidNickname(defaultUid == null ? null : nicknames.get(defaultUid));
        response.setCurrentUid(currentUid);
        List<AccountResponse.BoundUid> boundUidResponses = new ArrayList<>();
        for (Integer uid : boundUids) {
            if (uid == null) {
                continue;
            }
            AccountResponse.BoundUid boundUid = new AccountResponse.BoundUid();
            boundUid.setUid(uid);
            boundUid.setNickname(nicknames.get(uid));
            boundUid.setIsDefault(uid.equals(defaultUid));
            boundUid.setIsCurrent(uid.equals(currentUid));
            boundUidResponses.add(boundUid);
        }
        response.setBoundUids(boundUidResponses);
        return response;
    }
}
