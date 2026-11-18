package com.newzkl.platform.plugin.fission.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 品牌共建申请相关枚举
 *
 * <p>泽舟共建表单内的业务选项字典: 拟共建路径/拟共建模式/期望通道/生产方式,
 * 多选值整体落 JSON 列, 单选值按 IEnum code 落整型列</p>
 *
 * @author noah
 */
public class BrandCoopEnum {

    /**
     * 拟共建路径
     */
    @Getter
    @AllArgsConstructor
    public enum BuildPath implements IEnum<Integer> {
        /** 已有品牌升级 */
        UPGRADE(1, "已有品牌升级"),
        /** 知名孵化 */
        INCUBATION(2, "知名孵化"),
        /** 地标好物 */
        LANDMARK(3, "地标好物"),
        /** 非遗老字号 */
        HERITAGE(4, "非遗老字号"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 拟共建模式 (多选)
     */
    @Getter
    @AllArgsConstructor
    public enum CoopMode implements IEnum<Integer> {
        /** 产品升级 */
        PRODUCT_UPGRADE(1, "产品升级"),
        /** 品牌重塑 */
        BRAND_RESHAPE(2, "品牌重塑"),
        /** 科研赋能 */
        RESEARCH_EMPOWER(3, "科研赋能"),
        /** 共建品牌 */
        BRAND_COOP(4, "共建品牌"),
        /** 资本化 */
        CAPITALIZATION(5, "资本化"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 期望通道 (多选)
     */
    @Getter
    @AllArgsConstructor
    public enum ExpectChannel implements IEnum<Integer> {
        /** 直供分销 */
        DIRECT_SUPPLY(1, "直供分销"),
        /** 品牌共建 */
        BRAND_COOP(2, "品牌共建"),
        /** 线下渠道 */
        OFFLINE_CHANNEL(3, "线下渠道"),
        /** 出海 */
        OVERSEAS(4, "出海"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 生产方式
     */
    @Getter
    @AllArgsConstructor
    public enum ProduceType implements IEnum<Integer> {
        /** 自有工厂 */
        SELF_FACTORY(1, "自有工厂"),
        /** 代工 */
        OEM(2, "代工"),
        /** 混合 */
        MIXED(3, "混合"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
