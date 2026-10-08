package com.newzkl.platform.plugin.ruleTemplate.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 小程序页面路由枚举
 *
 * @author KC
 */
public class AppPageEnum {

    /**
     * 展示类型
     */
    @Getter
    @AllArgsConstructor
    public enum ShowType implements IEnum<String> {
        /** 文字 */
        TEXT("TEXT", "文字"),
        /** 图片 */
        IMAGE("IMAGE", "图片"),
        /** 视频 */
        VIDEO("VIDEO", "视频"),
        ;
        @EnumValue
        @JsonValue
        private final String code;
        private final String value;
    }
}
