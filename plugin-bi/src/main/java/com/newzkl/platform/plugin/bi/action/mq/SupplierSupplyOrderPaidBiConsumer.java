package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSupplyOrderPaidEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 供货订单支付成功消费者
 *
 * <p>消费 {@code order:supply:paid}: 订单全部支付成功 → 该供应商本月供货订单 +1。
 * 生产端已按"订单 × 供应商"去重(同一订单同一供应商多 SKU 只投一条), 消费侧只做 +1</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SUPPLY_PAID_BI_MESSAGE, tag = MQ.Tag.ORDER_SUPPLY_PAID)
public class SupplierSupplyOrderPaidBiConsumer extends AbstractMessageMQPushConsumer<BiSupplyOrderPaidEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSupplyOrderPaidEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供货订单支付成功消费, supplierId: {}, orderId: {}",
                message.getSupplierId(), message.getOrderId());
        supplierEventDomain.onSupplyOrderPaid(message.getSupplierId(), message.getOrderId(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
