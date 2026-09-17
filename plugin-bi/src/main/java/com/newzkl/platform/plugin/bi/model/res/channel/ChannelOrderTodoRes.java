package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商订单 TODO
 */
@Data
public class ChannelOrderTodoRes implements Serializable {

    /** 待发货订单数 */
    private Integer shipPendingCount;

    /** 售后待处理单数 */
    private Integer afterSalePendingCount;
}