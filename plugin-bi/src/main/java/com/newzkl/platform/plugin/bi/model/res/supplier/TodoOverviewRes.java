package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;

/**
 * 供应商待办总览
 *
 * <p>对应用户工作台「待办事项」卡片 5 项: 等待发货 / 售后单 / 库存紧张 / 商品售罄 / 待审核工单。
 * 均为当前存量, 由宽表补偿增量按 {@code TOTAL}(实时 + 全量日表)SUM 还原</p>
 */
@Data
public class TodoOverviewRes implements Serializable {

    /** 等待发货数量
     */
    private Integer waitDeliveryCount;

    /** 售后单数量
     */
    private Integer afterSaleCount;

    /** 库存紧张数量
     */
    private Integer stockWarnCount;

    /** 商品售罄数量
     */
    private Integer soldOutCount;

    /** 待审核工单数量
     */
    private Integer pendingWorkOrderCount;
}