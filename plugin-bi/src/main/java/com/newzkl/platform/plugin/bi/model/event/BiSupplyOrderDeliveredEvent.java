package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供货发货完成事件
 *
 * <p>BI 侧镜像 order 域的 {@code SupplyOrderDeliveredEvent}, 只保留统计需要的字段, 按字段名反序列化。
 * 生产端已按"订单 × 供应商"投影(该订单该供应商已无待发货 SKU 行), 故一条消息等价于该供应商
 * 「等待发货」-1 —— 与 {@link BiOrderGoodsSoldEvent} 派生的 +1 同粒度</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiSupplyOrderDeliveredEvent implements Serializable {

    /**
     * 订单主键
     */
    private Long orderId;

    /**
     * 归属供应商账号
     * @ext 取自 sku_order.supplier_id, 消费侧据此归集到该主体的宽表行, 不再反查订单域
     */
    private Long supplierId;

    /**
     * 业务真实发生时间(发货完成时刻 / 退款通过时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
