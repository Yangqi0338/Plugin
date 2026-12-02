package com.newzkl.platform.plugin.activity.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * CCI 月度订单聚合数据
 *
 * <p>活动订单关联表按月窗口聚合的汇总结果, 月度账单实时累加与月度任务回填共用</p>
 *
 * @author noah
 */
@Data
public class CciMonthAggregationDTO implements Serializable {

    /**
     * 订单数
     */
    private Integer orderCount;

    /**
     * 商品数
     * @ext 订单关联表 spu_id 去重口径
     */
    private Integer goodsCount;

    /**
     * 下单人数
     * @ext 订单关联表 reporter_account_id 去重口径
     */
    private Integer userCount;

    /**
     * 商品金额合计
     * @ext 订单关联表 goods_amount 求和, 项目月营收口径
     */
    private BigDecimal goodsAmountTotal;
}
