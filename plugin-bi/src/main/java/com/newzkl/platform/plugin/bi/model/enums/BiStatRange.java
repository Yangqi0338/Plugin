package com.newzkl.platform.plugin.bi.model.enums;

/**
 * BI 宽表聚合的时间范围策略
 *
 * <p>实时宽表只保留当天数据(历史行由 {@code DwsDayArchiveTask} 搬到日宽表), 故除"今日/昨日"外
 * 都必须叠加日表: 本月 = 实时(今天) + 日表(本月); 全部 = 实时(今天) + 全量日表</p>
 */
public enum BiStatRange {

    /** 今日: 仅实时表 */
    TODAY,

    /** 昨日: 仅日表(biz_date = 昨天, 实时表恒无昨天数据) */
    YESTERDAY,

    /** 本月: 实时表(今天) + 日表(biz_date 在本月) */
    MONTH,

    /** 全部: 实时表(今天) + 全量日表 */
    TOTAL
}
