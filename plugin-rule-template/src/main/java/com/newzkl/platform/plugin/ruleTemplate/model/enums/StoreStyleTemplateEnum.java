package com.newzkl.platform.plugin.ruleTemplate.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 门店样式模板枚举
 */
public final class StoreStyleTemplateEnum {

    private StoreStyleTemplateEnum() {
    }

    /**
     * 模板来源类型。
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        NORMAL(0, "普通模板"),
        MODEL_SHOP(1, "样板店模板"),
        REFERENCE(2, "引用模板");

        @JsonValue
        @EnumValue
        private final Integer code;
        private final String value;
    }

    /**
     * 模板状态
     */
    @Getter
    @AllArgsConstructor
    public enum State implements IEnum<Integer> {
        AUDITING(-2, "待审核"),
        DEFAULT(-1, "默认"),
        DISABLE(0, "禁用"),
        ENABLE(1, "启用"),
        ACTIVE(2, "活跃");

        /**
         * 状态编码
         */
        @JsonValue
        @EnumValue
        private final Integer code;

        /**
         * 状态名称
         */
        private final String value;
    }
}

