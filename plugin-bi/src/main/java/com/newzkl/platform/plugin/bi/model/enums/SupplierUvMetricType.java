package com.newzkl.platform.plugin.bi.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 供应商去重 UV 口径
 *
 * <p>对应宽表 {@code metric_type}, 存库用枚举 code; 一行 = (供应商, 日, 口径, 对象)</p>
 */
@Getter
@AllArgsConstructor
public enum SupplierUvMetricType implements IEnum<String> {

    /** 买家去重口径 */
    PAY_BUYER("PAY_BUYER", "买家"),
    /** 商品访客去重口径 */
    GOODS_VISIT("GOODS_VISIT", "访客"),
    /** 商品点击人去重口径 */
    GOODS_CLICK("GOODS_CLICK", "点击人"),
    ;

    /**
     * 落库口径值
     */
    @EnumValue
    @JsonValue
    private final String code;

    /**
     * 口径描述
     */
    private final String value;
}
