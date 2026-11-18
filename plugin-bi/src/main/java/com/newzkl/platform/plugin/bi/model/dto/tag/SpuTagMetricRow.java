package com.newzkl.platform.plugin.bi.model.dto.tag;

import lombok.Data;

/**
 * SPU 统计指标聚合行
 */
@Data
public class SpuTagMetricRow {
    /**
     * 平台原始商品主键
     */
    private Long spuId;
    /**
     * 有效支付订单数
     */
    private Long payOrderCount;
    /**
     * 售后订单数
     */
    private Long afterSaleOrderCount;
}
