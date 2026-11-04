package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/** 供应商工作台经营总览 */
@Data
public class SupplierWorkbenchOverviewRes implements Serializable {

    /** 今日交易指标 */
    private TradeMetrics todayTrade = new TradeMetrics();

    /** 昨日交易指标 */
    private TradeMetrics yesterdayTrade = new TradeMetrics();

    /** 交易环比 */
    private TradeRatios tradeRatios = new TradeRatios();

    /** 今日流量指标 */
    private TrafficMetrics todayTraffic = new TrafficMetrics();

    /** 昨日流量指标 */
    private TrafficMetrics yesterdayTraffic = new TrafficMetrics();

    /** 流量环比 */
    private TrafficRatios trafficRatios = new TrafficRatios();

    /** 当前值 */
    private CurrentMetrics current = new CurrentMetrics();

    @Data
    public static class TradeMetrics implements Serializable {
        /** 成交金额 */
        private Money payAmount = Money.ZERO;
        /** 成交订单数 */
        private Integer payOrderCount = 0;
        /** 成交人数 */
        private Integer buyerCount = 0;
        /** 退款金额 */
        private Money refundAmount = Money.ZERO;
        /** 退款订单量 */
        private Integer refundOrderCount = 0;
    }

    @Data
    public static class TradeRatios implements Serializable {
        private BigDecimal payAmountRatio;
        private BigDecimal payOrderCountRatio;
        private BigDecimal buyerCountRatio;
        private BigDecimal refundAmountRatio;
        private BigDecimal refundOrderCountRatio;
    }

    @Data
    public static class TrafficMetrics implements Serializable {
        /** 商品总访客数 */
        private Integer visitorCount = 0;
        /** 商品点击人数 */
        private Integer clickCount = 0;
    }

    @Data
    public static class TrafficRatios implements Serializable {
        private BigDecimal visitorCountRatio;
        private BigDecimal clickCountRatio;
    }

    @Data
    public static class CurrentMetrics implements Serializable {
        private Integer onShelfSkuCount = 0;
        private Integer pendingAuditSkuCount = 0;
        private Integer distributedMarketCount = 0;
        private Integer coveredChannelCount = 0;
        private Money depositAmount = Money.ZERO;
        private Integer seatUsed = 0;
        private Integer seatTotal = 0;
    }
}
