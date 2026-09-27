package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单创建(下单)事件
 *
 * <p>消费 {@code order:create}(下单即 +1, 仅增不减, **非已支付**), 写 overview 首页实时概况
 * OverviewDO.gmv(下单交易额) 与 OverviewDO.orderCount。admin 概况不按主体过滤, 故无需 userId。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiOrderCreatedEvent implements Serializable {

    /** 订单主键 */
    private Long orderId;

    /** 订单交易额(下单时, 由生产方携带)
     * @ext 生产方负载为元数值, 反序列化按元解读
     */
    private Money amount;

    /** 业务真实发生时间(下单时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}