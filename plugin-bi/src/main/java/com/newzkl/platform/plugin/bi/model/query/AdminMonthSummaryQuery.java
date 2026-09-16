package com.newzkl.platform.plugin.bi.model.query;

import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 首页·本月累计查询
 *
 * <p>本月口径 = 实时表(今天) + 日表(本月 1 日至今)。无区间参数: 应用层装配月初/今天边界。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AdminMonthSummaryQuery extends QuerySupport {
}