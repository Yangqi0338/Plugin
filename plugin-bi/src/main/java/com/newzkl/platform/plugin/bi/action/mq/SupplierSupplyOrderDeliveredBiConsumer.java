package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSupplyOrderDeliveredEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 供货发货完成消费者
 *
 * <p>消费 {@code order:supply:delivered}: 该供应商在该订单的待发货已清零(平台发货完成, 或未发货行被
 * 退款关闭) → 该供应商「等待发货」-1。生产端已按"订单 × 供应商"投影, 消费侧只做 -1</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SUPPLY_DELIVERED_BI_MESSAGE, tag = MQ.Tag.ORDER_SUPPLY_DELIVERED)
public class SupplierSupplyOrderDeliveredBiConsumer extends AbstractMessageMQPushConsumer<BiSupplyOrderDeliveredEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSupplyOrderDeliveredEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供货发货完成消费, supplierId: {}, orderId: {}",
                message.getSupplierId(), message.getOrderId());
        supplierEventDomain.onSupplyOrderDelivered(message.getSupplierId(), message.getOrderId(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
