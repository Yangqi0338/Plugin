package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;

import java.time.LocalDateTime;

/**
 * MMT 首页月度趋势统计领域
 */
public interface MmtHomeMonthTrendDomain {

    /**
     * 汇总本月及上月同期的结算金额与销售订单趋势
     *
     * @param scope 当前小中台范围
     * @param now 当前业务时刻
     * @return 月度趋势
     */
    MmtHomeMonthTrendRes monthTrend(MmtHomeScope scope, LocalDateTime now);
}
