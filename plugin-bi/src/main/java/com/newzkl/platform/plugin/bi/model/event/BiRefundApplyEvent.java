package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 发起售后申请事件
 *
 * <p>BI 侧镜像 order 域的 {@code RefundApplyEvent}, 只保留统计需要的字段, 按字段名反序列化。
 * 一条消息 = 一张售后单申请, 语义 = 该供应商「进行中售后单」+1</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiRefundApplyEvent implements Serializable {

    /**
     * 售后单主键
     */
    private Long refundId;

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 归属供应商账号
     * @ext 取自 refund.supplier_id, 消费侧据此归集到该主体的宽表行, 不再反查订单域
     */
    private Long supplierId;

    /**
     * 业务真实发生时间(售后申请时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
