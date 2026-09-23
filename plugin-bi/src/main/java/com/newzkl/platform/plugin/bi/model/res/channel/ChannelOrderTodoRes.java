package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商订单 TODO
 */
@Data
public class ChannelOrderTodoRes implements Serializable {

    /** 待发货订单数
     * @ext 订单状态 WAIT_DELIVERY 存量
     */
    private Integer shipPendingCount;

    /** 售后待处理单数
     * @ext 售后状态 CHANNEL_WAIT 存量
     */
    private Integer afterSalePendingCount;
}