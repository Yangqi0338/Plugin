package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应商工作台经营总览
 */
@Data
public class SupplierWorkbenchOverviewRes implements Serializable {

    /**
     * 统计周期
     */
    private SupplierOverviewPeriod period = SupplierOverviewPeriod.TODAY;

    /**
     * 本周期交易指标
     */
    private TradeMetrics currentTrade = new TradeMetrics();

    /**
     * 上周期交易指标
     */
    private TradeMetrics previousTrade = new TradeMetrics();

    /**
     * 本周期流量指标
     */
    private TrafficMetrics currentTraffic = new TrafficMetrics();

    /**
     * 上周期流量指标
     */
    private TrafficMetrics previousTraffic = new TrafficMetrics();

    /**
     * 交易指标
     */
    @Data
    public static class TradeMetrics implements Serializable {

        /**
         * 成交金额
         *
         * @ext 单位分
         */
        private Money payAmount = Money.ZERO;

        /**
         * 成交订单数
         */
        private Integer payOrderCount = 0;

        /**
         * 成交人数
         */
        private Integer buyerCount = 0;

        /**
         * 退款金额
         *
         * @ext 单位分
         */
        private Money refundAmount = Money.ZERO;

        /**
         * 退款订单量
         */
        private Integer refundOrderCount = 0;

        /**
         * 支付转化率
         *
         * @ext 单位 %, 保留 2 位小数; 成交人数 / 商品访客数 × 100, 访客数为 0 时返回 0
         */
        private BigDecimal payConversionRate = BigDecimal.ZERO;
    }

    /**
     * 流量指标
     */
    @Data
    public static class TrafficMetrics implements Serializable {

        /**
         * 商品总访客数
         *
         * @ext 由客户端商品详情访问上报写入
         */
        private Integer visitorCount = 0;
    }
}
