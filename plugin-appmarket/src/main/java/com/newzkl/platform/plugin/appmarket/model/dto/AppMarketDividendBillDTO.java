package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 应用市场分红账单
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketDividendBillDTO extends BaseDTO {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 结算周期
     */
    private String billMonth;

    /**
     * 分红比例快照
     */
    private BigDecimal dividendRatio;

    /**
     * 分红条件快照
     */
    private AppMarketEnum.DividendCondition dividendCondition;

    /**
     * 分红奖励名称快照
     */
    private String dividendAwardName;

    /**
     * 项目月营收统计值
     */
    private Money projectRevenue;

    /**
     * 调整后项目月营收
     */
    private Money adjustedRevenue;

    /**
     * 结算订单数
     * @ext 账单周期内应用类型支付成功的去重订单数
     */
    private Integer settleOrderCount;

    /**
     * 结算商品数
     * @ext 账单周期内应用订单命中明细的商品 SPU 去重数
     */
    private Integer settleGoodsCount;

    /**
     * 预结算分红池
     */
    private Money preSettleDividend;

    /**
     * 实际结算分红池
     */
    private Money actualSettleDividend;

    /**
     * 月总销售业绩
     */
    private Money totalSalesAmount;

    /**
     * 参与人数
     */
    private Integer participantCount;

    /**
     * 账单状态
     */
    private AppMarketEnum.DividendBillState state;

    /**
     * 结算发起时间
     */
    private LocalDateTime settleTime;
}
