package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Data;

/** 供应商工作台待办当前值 */
@Data
public class SupplierTodoCountInfo {

    /** 经营待办 */
    private Integer operationTodoCount = 0;

    /** 待处理违规 */
    private Integer pendingViolationCount = 0;

    /** 待发货 */
    private Integer waitDeliveryCount = 0;

    /** 即将超时 */
    private Integer nearTimeoutCount = 0;

    /** 待处理售后 */
    private Integer pendingAfterSaleCount = 0;

    /** 库存紧张 */
    private Integer lowStockCount = 0;

    /** 商品售罄 */
    private Integer soldOutCount = 0;
}
