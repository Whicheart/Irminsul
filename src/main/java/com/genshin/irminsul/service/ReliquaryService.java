package com.genshin.irminsul.service;

import com.genshin.irminsul.common.BizException;
import com.genshin.irminsul.dto.reliquary.ReliquaryBaseInfoResponse;
import com.genshin.irminsul.dto.reliquary.ReliquaryPropRankResponse;
import com.genshin.irminsul.dto.reliquary.ReliquarySetListResponse;
import java.util.List;

/**
 * 圣遗物业务接口
 */
public interface ReliquaryService {

    /**
     * 查询圣遗物套装列表
     *
     * @param name  套装名称关键词，可选
     * @param ranks 星级筛选，可选
     * @return 套装简要列表
     */
    List<ReliquarySetListResponse.RelicSetBrief> getReliquaryList(String name, List<Integer> ranks);

    /**
     * 查询圣遗物套装详情
     *
     * @param id 套装 ID
     * @return 套装详情
     * @throws BizException 圣遗物套装不存在时抛出，错误码为 404
     */
    ReliquaryBaseInfoResponse getReliquaryBaseInfo(Integer id);

    /**
     * 查询各星级圣遗物的主副词条档位
     *
     * @return 按星级分组的词条档位
     */
    ReliquaryPropRankResponse getReliquaryPropRank();
}
