package com.newzkl.platform.plugin.bi.domain.tag;

/**
 * SPU 统计指标
 *
 * @param spuId               商品主键
 * @param payOrderCount       有效支付订单数
 * @param afterSaleOrderCount 售后订单数
 */
public record SpuTagMetric(Long spuId, long payOrderCount, long afterSaleOrderCount) {
}
