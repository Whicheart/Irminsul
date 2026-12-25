package com.genshin.irminsul.dto.playerdata;

import java.util.List;
import lombok.Data;

/** 指定 UID 的展示柜角色列表 */
@Data
public class CharacterListResponse {

    // 展示柜角色简要信息
    private List<CharacterBrief> characters;

    // 展示柜角色简要信息
    @Data
    public static class CharacterBrief {

        // 角色 ID
        private Integer avatarId;

        // 角色名称
        private String name;

        // 头像图标名
        private String iconName;

        // 角色等级
        private Integer level;
    }
}
