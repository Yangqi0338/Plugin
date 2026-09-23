package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商 HOME 总览
 *
 * <p>本周/本月交易走势见独立接口 {@code /bi/channel/weekTrend}、{@code /bi/channel/monthTrend}
 * → List&lt;TradeTrendItemRes&gt;</p>
 */
@Data
public class HomeOverviewRes implements Serializable {

    /** 总订单金额
     * @ext 单位元; 实时表(今天) + 全量日表累计
     */
    private Money totalOrderAmount;

    /** 总订单数
     */
    private Integer totalOrderCount;

    /** 采购金余额
     * @ext 单位元; 钱包当前值, 不走宽表
     */
    private Money purchaseBalance;

    /** 商品席位
     */
    private Integer seatTotal;

    /** 今日收益
     * @ext 单位元; 仅实时表
     */
    private Money todayIncome;

    /** 昨日收益
     * @ext 单位元; 仅日表 biz_date = 昨天
     */
    private Money yesterdayIncome;

    /** 今日支付金额
     * @ext 单位元; 口径同订单金额(order_amount), 仅实时表
     */
    private Money todayPayAmount;

    /** 昨日支付金额
     * @ext 单位元; 口径同订单金额(order_amount), 仅日表 biz_date = 昨天
     */
    private Money yesterdayPayAmount;

    /** 今日订单数
     */
    private Integer todayOrderCount;

    /** 昨日订单数
     */
    private Integer yesterdayOrderCount;
}