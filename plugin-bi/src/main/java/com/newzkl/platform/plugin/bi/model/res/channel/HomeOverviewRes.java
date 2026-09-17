package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 渠道商 HOME 总览
 *
 * <p>本周/本月交易走势见独立接口 {@code /bi/channel/weekTrend}、{@code /bi/channel/monthTrend}
 * → List&lt;TradeTrendItemRes&gt;。</p>
 */
@Data
public class HomeOverviewRes implements Serializable {

    /** 总订单金额(元) */
    private BigDecimal totalOrderAmount;

    /** 总订单数 */
    private Integer totalOrderCount;

    /** 采购金余额(元) */
    private BigDecimal purchaseBalance;

    /** 商品席位 */
    private Integer seatTotal;

    /** 今日收益(元) */
    private BigDecimal todayIncome;

    /** 昨日收益(元) */
    private BigDecimal yesterdayIncome;

    /** 今日支付金额(元) */
    private BigDecimal todayPayAmount;

    /** 昨日支付金额(元) */
    private BigDecimal yesterdayPayAmount;

    /** 今日订单数 */
    private Integer todayOrderCount;

    /** 昨日订单数 */
    private Integer yesterdayOrderCount;
}