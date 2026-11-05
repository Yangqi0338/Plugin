package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 供应商工作台本月趋势
 */
@Data
public class SupplierWorkbenchTrendRes implements Serializable {

    /**
     * 结算金额趋势
     */
    private TrendSeries settlement = new TrendSeries();

    /**
     * 供货订单趋势
     */
    private TrendSeries supplyOrder = new TrendSeries();

    /**
     * 趋势序列
     */
    @Data
    public static class TrendSeries implements Serializable {

        /**
         * 本月序列
         */
        private List<TrendPoint> currentMonth = new ArrayList<>();

        /**
         * 上月同期序列
         */
        private List<TrendPoint> previousMonth = new ArrayList<>();

        /**
         * 本月合计
         */
        private Money currentTotal = Money.ZERO;

        /**
         * 上月同期合计
         */
        private Money previousTotal = Money.ZERO;

        /**
         * 本月合计笔数
         */
        private Long currentCount;

        /**
         * 上月同期合计笔数
         */
        private Long previousCount;

        /**
         * 环比
         *
         * @ext 单位 %
         */
        private BigDecimal momRatio;
    }

    /**
     * 趋势数据点
     */
    @Data
    public static class TrendPoint implements Serializable {

        /**
         * 日期
         *
         * @ext 格式 yyyy-MM-dd
         */
        private String date;

        /**
         * 金额
         *
         * @ext 结算金额序列使用, 单位分
         */
        private Money amount;

        /**
         * 订单数
         *
         * @ext 供货订单序列使用
         */
        private Integer count;
    }
}
