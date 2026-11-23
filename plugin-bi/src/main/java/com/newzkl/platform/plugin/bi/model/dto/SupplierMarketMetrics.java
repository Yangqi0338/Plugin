package com.newzkl.platform.plugin.bi.model.dto;

/**
 * 绑定市场商品和渠道选品的聚合结果
 *
 * @param goodsCount 市场范围内去重商品数
 * @param todaySelectionCount 今日选品记录数
 * @param selectionCount 选品记录总数
 * @param convertedSelectionCount 七天内上架的选品记录数
 * @param sellingChannelCount 当前在售渠道商数
 */
public record SupplierMarketMetrics(long goodsCount, long todaySelectionCount, long selectionCount,
                                    long convertedSelectionCount, long sellingChannelCount) {
}
