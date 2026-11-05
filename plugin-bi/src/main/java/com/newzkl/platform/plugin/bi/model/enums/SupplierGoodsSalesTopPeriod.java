package com.newzkl.platform.plugin.bi.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 供应商商品销量 TOP5 统计周期
 *
 * <p>区间包含今日并向前推算</p>
 */
@Getter
@AllArgsConstructor
public enum SupplierGoodsSalesTopPeriod {

    /** 近 7 天 */
    LAST_7_DAYS(7, "近7天"),
    /** 近 30 天 */
    LAST_30_DAYS(30, "近30天"),
    ;

    /** 周期天数 */
    private final int days;

    /** 周期描述 */
    private final String value;
}
