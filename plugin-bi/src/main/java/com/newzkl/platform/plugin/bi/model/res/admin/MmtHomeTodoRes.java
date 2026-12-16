package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;

/**
 * MMT 首页待办事项响应
 */
@Data
public class MmtHomeTodoRes implements Serializable {

    /**
     * 待发货会员订单数
     */
    private Integer waitDeliveryCount = 0;

    /**
     * 已超时会员订单数
     */
    private Integer overdueCount = 0;

    /**
     * 售后中会员订单数
     */
    private Integer refundingOrderCount = 0;

    /**
     * 商品售罄铺货行数
     */
    private Integer soldOutCount = 0;

    /**
     * 待处理违规数
     *
     * @ext 当前无事实源，固定返回 0
     */
    private Integer pendingViolationCount = 0;

    /**
     * 待审核入驻数
     *
     * @ext 当前无事实源，固定返回 0
     */
    private Integer pendingEntryAuditCount = 0;
}
