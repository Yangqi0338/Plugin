package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会员订单正式提交事件
 *
 * <p>消费 {@code order:create}(仅会员正式落库后投递, 仅增不减, **非已支付**), 写 overview 首页实时概况
 * OverviewDO.gmv(正式提交交易额) 与 OverviewDO.orderCount。admin 概况不按主体过滤, 故无需 userId。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiOrderCreatedEvent implements Serializable {

    /** 订单主键 */
    private Long orderId;

    /** 渠道商账号 */
    private Long channelId;

    /** 门店主键 */
    private Long storeId;

    /** 订单交易额(正式提交时, 由生产方携带)
     * @ext 按元解读
     */
    private Money amount;

    /** 业务真实发生时间(正式提交时刻, 由生产方携带) */
    private LocalDateTime occurredAt;
}
