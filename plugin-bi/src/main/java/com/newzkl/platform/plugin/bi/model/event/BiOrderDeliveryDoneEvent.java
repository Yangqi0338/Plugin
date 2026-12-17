package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单全部发货完成事件(BI 侧镜像)
 *
 * <p>一行消息 = 一笔订单全部有效 SKU 发货完成; 部分发货不投递, 消费侧按订单去重写供货订单行</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiOrderDeliveryDoneEvent implements Serializable {

    /** 交易单主键 */
    private Long orderId;

    /** 交易单号 */
    private String orderNo;

    /** 归属供应商账号 */
    private Long supplierId;

    /** 订单归属门店 */
    private Long storeId;

    /** 全部发货完成时间 */
    private LocalDateTime occurredAt;

    /** 归属渠道商账号 (门店流量宽表主体隔离 user_id) */
    private Long channelId;
}
