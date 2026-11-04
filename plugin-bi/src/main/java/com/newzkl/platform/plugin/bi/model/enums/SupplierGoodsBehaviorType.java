package com.newzkl.platform.plugin.bi.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 供应商商品行为类型
 *
 * <p>对应流量宽表 {@code behavior_type}; 行为与 UV 口径的对应关系只在此维护</p>
 */
@Getter
@AllArgsConstructor
public enum SupplierGoodsBehaviorType implements IEnum<String> {

    /** 商品浏览 */
    VISIT("VISIT", "浏览", SupplierUvMetricType.GOODS_VISIT),
    /** 商品点击 */
    CLICK("CLICK", "点击", SupplierUvMetricType.GOODS_CLICK),
    ;

    /**
     * 落库行为值
     */
    @EnumValue
    @JsonValue
    private final String code;

    /**
     * 行为描述
     */
    private final String value;

    /**
     * 行为对应的 UV 口径
     */
    private final SupplierUvMetricType metricType;

    /**
     * 按落库行为值匹配
     *
     * @param code 落库行为值
     * @return 匹配的枚举, 未匹配返回 null
     */
    public static SupplierGoodsBehaviorType getByCode(String code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
