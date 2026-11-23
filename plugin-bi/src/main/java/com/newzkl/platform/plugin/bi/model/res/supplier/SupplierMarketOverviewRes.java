package com.newzkl.platform.plugin.bi.model.res.supplier;

import java.math.BigDecimal;
import java.util.List;

/**
 * 供应商已绑定市场的商品总览
 *
 * @param marketNames 已绑定的市场名称
 * @param goodsCount 已绑定市场的去重商品数
 * @param todaySelectionCount 今日市场商品选品数
 * @param selectionConversionRate 七天内转铺率百分数，33.33 表示 33.33%
 * @param sellingChannelCount 当前在售渠道商数
 */
public record SupplierMarketOverviewRes(List<String> marketNames, long goodsCount, long todaySelectionCount,
                                        BigDecimal selectionConversionRate, long sellingChannelCount) {
}
