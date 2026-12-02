package com.newzkl.platform.plugin.activity.model.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * CCI 月账单营收行数据
 *
 * <p>订单关联表按结算窗口游标分批读出的营收统计行 (窗口分批防大月 OOM), 仅携个人业绩
 * 汇总所需最小列</p>
 *
 * @author noah
 */
@Data
public class CciMonthRevenueRowDTO {

    /**
     * 订单ID
     * @ext 游标分批遍历的排序键
     */
    private Long orderId;

    /**
     * 下单人账号ID
     */
    private Long reporterAccountId;

    /**
     * 订单商品金额
     * @ext 营收口径 (订单 goods_amount), 裸 BigDecimal 避免自定义金额类型在注解 SQL 下的映射问题
     */
    private BigDecimal goodsAmount;
}
