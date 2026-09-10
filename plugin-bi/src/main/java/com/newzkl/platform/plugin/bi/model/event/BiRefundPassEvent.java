package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款通过事件
 * @ext REFUND_PASS 触发, 含退款金额与商品维度
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiRefundPassEvent implements Serializable {

    /** 售后单ID */
    private Long id;

    /** 订单ID */
    private Long orderId;

    /** 商品ID */
    private Long goodsId;

    /** 退款金额(元) */
    private BigDecimal refundAmount;

    /** 业务真实发生时间(退款通过时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}
