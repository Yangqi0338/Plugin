package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * MMT 首页月度渠道商结算金额与销售订单趋势
 */
@Data
public class MmtHomeMonthTrendRes implements Serializable {

    /** 本月结算金额汇总 */
    private MmtHomeMetricRes.MoneyMetric settlementAmount = new MmtHomeMetricRes.MoneyMetric();

    /** 本月销售订单汇总 */
    private MmtHomeMetricRes.CountMetric salesOrderCount = new MmtHomeMetricRes.CountMetric();

    /** 本月逐日序列 */
    private List<DayItem> currentDays = new ArrayList<>();

    /** 上月同期逐日序列 */
    private List<DayItem> previousDays = new ArrayList<>();

    /**
     * 逐日指标
     */
    @Data
    public static class DayItem implements Serializable {

        /** 日期(yyyy-MM-dd) */
        private String date;

        /** 当日渠道商结算金额 */
        private Money settlementAmount = Money.ZERO;

        /** 当日销售订单数 */
        private Integer salesOrderCount = 0;
    }
}
