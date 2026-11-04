package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 供应商工作台本月趋势 */
@Data
public class SupplierWorkbenchTrendRes implements Serializable {

    /** 结算金额趋势 */
    private TrendSeries settlement = new TrendSeries();

    /** 供货订单趋势 */
    private TrendSeries supplyOrder = new TrendSeries();

    @Data
    public static class TrendSeries implements Serializable {
        private List<TrendPoint> currentMonth = new ArrayList<>();
        private List<TrendPoint> previousMonth = new ArrayList<>();
        private Money currentTotal = Money.ZERO;
        private Money previousTotal = Money.ZERO;
        /** 供货订单序列合计笔数 */
        private Long currentCount;
        /** 上月同期供货订单合计笔数 */
        private Long previousCount;
        private BigDecimal momRatio;
    }

    @Data
    public static class TrendPoint implements Serializable {
        /** 日期 yyyy-MM-dd */
        private String date;
        /** 结算金额(结算序列使用) */
        private Money amount;
        /** 订单数(供货订单序列使用) */
        private Integer count;
    }
}
