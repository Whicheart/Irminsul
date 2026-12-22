package com.genshin.irminsul.service;

import com.genshin.irminsul.dto.enka.EnkaFetchResponse;

/** Enka 数据获取业务 */
public interface EnkaService {

    /**
     * 按 UID 获取一次 Enka 数据，自动执行获取频率检查与结果完整性校验
     *
     * @param uid 9 位原神 UID
     * @return 获取结果分类及完整成功时的原始响应
     */
    EnkaFetchResponse fetch(Integer uid);
}
