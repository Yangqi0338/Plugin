package com.newzkl.platform.plugin.bi.model.res.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应商 HOME 总览
 *
 * <p>供货结算趋势见独立接口 {@code /bi/supplier/settleTrend} → List&lt;SettleTrendItemRes&gt;</p>
 */
@Data
public class HomeOverviewRes implements Serializable {

    /** 在架供货SKU
     */
    private Integer onShelfSkuCount;

    /**
     * 当前待审核商品数量
     * @ext 按供应商账号统计审核状态为 AUDITING 的 SPU 数量，单位个
     */
    private Integer pendingAuditCount;

    /** 已分发市场
     */
    private Integer distributedMarketCount;

    /** 覆盖渠道(家)
     */
    private Integer coveredChannelCount;

    /** 本月供货订单(单)
     */
    private Integer monthSupplyOrderCount;

    /** 本月供货订单环比(%)
     * @ext 比率而非金额, 保留 BigDecimal
     */
    private BigDecimal orderMomRatio;

    /** 本月结算金额
     * @ext 单位元; 实时表(今天) + 本月日表累计
     */
    private Money monthSettleAmount;
}
