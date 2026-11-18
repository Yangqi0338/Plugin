package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * BI 侧镜像订单域的售后单事件
 *
 * <p>按字段名反序列化; 创建事件 sourceState 为空, 其余为状态迁移。</p>
 */
@Data
public class BiRefundStateEvent implements Serializable {

    /**
     * 售后单ID
     */
    private Long refundId;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 下单主体账户ID
     */
    private Long channelId;

    /**
     * 订单类型
     */
    private OrderEnum.OrderType orderType;

    /**
     * 变更前状态, 创建时为空
     */
    private RefundEnum.State sourceState;

    /**
     * 当前状态
     */
    private RefundEnum.State newState;

    /**
     * 涉及的商品ID
     */
    private List<Long> spuIds;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;
}
