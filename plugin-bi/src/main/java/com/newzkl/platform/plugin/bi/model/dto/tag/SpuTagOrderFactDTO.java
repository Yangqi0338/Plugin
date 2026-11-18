package com.newzkl.platform.plugin.bi.model.dto.tag;

import lombok.Data;

import java.time.LocalDate;

/**
 * SPU 统计标的事实写入项
 */
@Data
public class SpuTagOrderFactDTO {
    /**
     * 订单主键
     */
    private Long orderId;
    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * 平台原始商品主键
     */
    private Long spuId;
    /**
     * 支付日期, 统计窗口归属
     */
    private LocalDate bizDate;
    /**
     * 下单件数
     */
    private Integer orderedCount;
}
