package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 智能中心·概览查询
 *
 * <p>累计口径 = 实时表(今天) + 全量日表; 无区间参数。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AiOverviewQuery extends QuerySupport {
}
