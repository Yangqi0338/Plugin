    package com.newzkl.platform.plugin.bi.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 供应商工作台总览统计周期
 *
 * <p>区间均包含今日并按自然日向前推算; 上周期为紧邻本周期前面的等长区间</p>
 */
@Getter
@AllArgsConstructor
public enum SupplierOverviewPeriod {

    /** 今日 */
    TODAY(1, "今日"),
    /** 近 3 天 */
    LAST_3_DAYS(3, "近3天"),
    /** 近 7 天 */
    LAST_7_DAYS(7, "近7天"),
    /** 近 30 天 */
    LAST_30_DAYS(30, "近30天"),
    ;

    /** 周期天数(含今日) */
    private final int days;

    /** 周期描述 */
    private final String value;
}
