package com.newzkl.platform.plugin.appmarket.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 应用市场相关枚举
 *
 * <p>应用类型决定基础配置归属, 状态只做启用/停用</p>
 *
 * @author noah
 */
public class AppMarketEnum {

    /**
     * 应用类型
     */
    @Getter
    @AllArgsConstructor
    public enum AppType implements IEnum<Integer> {
        /** 合伙人报单 */
        PARTNER_ORDER(1, "合伙人报单"),
        /** 线上店主 */
        ONLINE_STORE_OWNER(2, "线上店主"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找应用类型
         *
         * @param code 枚举编码, 可空
         * @return 匹配的应用类型, 未匹配返回 null
         */
        public static AppType of(Integer code) {
            if (code == null) {
                return null;
            }
            for (AppType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 启用状态
     */
    @Getter
    @AllArgsConstructor
    public enum Status implements IEnum<Integer> {
        /** 启用 */
        ENABLED(1, "启用"),
        /** 停用 */
        DISABLED(2, "停用"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;

        /**
         * 按 code 查找状态
         *
         * @param code 枚举编码, 可空
         * @return 匹配的状态, 未匹配返回 null
         */
        public static Status of(Integer code) {
            if (code == null) {
                return null;
            }
            for (Status status : values()) {
                if (status.getCode().equals(code)) {
                    return status;
                }
            }
            return null;
        }
    }
}
