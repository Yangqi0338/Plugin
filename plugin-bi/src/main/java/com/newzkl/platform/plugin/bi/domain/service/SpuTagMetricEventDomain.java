package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiRefundStateEvent;

/**
 * SPU 统计标签事实写入
 *
 * <p>重复投递由 MQ 本地消息的消费组事务幂等保证; 支付事实自身再以
 * {@code (order_id, spu_id)} 唯一键兜底。</p>
 */
public interface SpuTagMetricEventDomain {
    /**
     * 支付成功写成交事实
     *
     * @param event 售出事件
     */
    void onOrderPaid(BiOrderGoodsSoldEvent event);

    /**
     * 退款成功累计退款件数
     *
     * @param event 退款事件
     */
    void onRefundPass(BiRefundPassEvent event);

    /**
     * 售后创建/关闭更新售后状态
     *
     * @param event     售后单事件
     * @param cancelled 是否撤销/关闭
     */
    void onRefundState(BiRefundStateEvent event, boolean cancelled);
}
