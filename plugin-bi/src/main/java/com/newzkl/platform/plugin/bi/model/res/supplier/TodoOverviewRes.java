package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;

/**
 * 供应商待办总览
 *
 * <p>对应用户工作台「待办事项」卡片 3 项: 等待发货 / 售后单 / 待审核工单。
 * 均为当前存量, 直读 Base 订单/售后事实表与 plugin-audit 工单事实表</p>
 */
@Data
public class TodoOverviewRes implements Serializable {

    /** 等待发货数量
     */
    private Integer waitDeliveryCount;

    /** 售后单数量
     */
    private Integer afterSaleCount;

    /** 待审核工单数量
     */
    private Integer pendingWorkOrderCount;
}