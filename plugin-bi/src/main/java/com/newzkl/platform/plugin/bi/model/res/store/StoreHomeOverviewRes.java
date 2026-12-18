package com.newzkl.platform.plugin.bi.model.res.store;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 门店经营数据总览(数字门店 App 首页)
 *
 * <p>统计周期固定近 30 天, 本期与上期(紧邻上一个 30 天区间)各一份指标, 环比由前端按两期数值计算</p>
 */
@Data
public class StoreHomeOverviewRes implements Serializable {

    /**
     * 本期经营指标
     */
    private TradeMetrics current = new TradeMetrics();

    /**
     * 上期经营指标(紧邻本期的等长区间)
     */
    private TradeMetrics previous = new TradeMetrics();

    /**
     * 门店经营指标
     */
    @Data
    public static class TradeMetrics implements Serializable {

        /**
         * 有效购买人数
         *
         * @ext 区间内门店支付买家去重数
         */
        private Integer buyerCount = 0;

        /**
         * 新客人数
         *
         * @ext 买家首单日落在区间内的买家数
         */
        private Integer newBuyerCount = 0;

        /**
         * 支付订单数
         *
         * @ext 按订单ID去重, 同一订单多供应商分摊行不重复计
         */
        private Integer payOrderCount = 0;

        /**
         * 支付金额
         *
         * @ext 单位分
         */
        private Money payAmount = Money.ZERO;

        /**
         * 退款金额
         *
         * @ext 单位分
         */
        private Money refundAmount = Money.ZERO;

        /**
         * 退款订单数
         *
         * @ext 按订单ID去重
         */
        private Integer refundOrderCount = 0;

        /**
         * 客单价
         *
         * @ext 支付金额 / 支付订单数, 订单数为 0 时返回 0, 单位分
         */
        private Money avgOrderAmount = Money.ZERO;

        /**
         * 复购率
         *
         * @ext 单位 %, 保留 2 位小数; 区间内下单 2 次及以上买家数 / 有效购买人数 × 100
         */
        private BigDecimal repurchaseRate = BigDecimal.ZERO;
    }
}
