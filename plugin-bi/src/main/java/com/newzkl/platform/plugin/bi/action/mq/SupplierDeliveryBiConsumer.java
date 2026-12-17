package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiOrderDeliveryDoneEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 订单全部发货完成消费者: 供应商供货订单增量 + 门店经营数据流履约发货增量 (同消费组内 fan-out)
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_DELIVERY_DONE_BI_MESSAGE, tag = MQ.Tag.ORDER_DELIVERY_DONE)
public class SupplierDeliveryBiConsumer extends AbstractMessageMQPushConsumer<BiOrderDeliveryDoneEvent> {

    private final SupplierEventDomain supplierEventDomain;

    private final StoreFlowEventDomain storeFlowEventDomain;

    @Override
    public void remoteProcess(BiOrderDeliveryDoneEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        supplierEventDomain.onOrderDelivered(message, eventId);
        storeFlowEventDomain.onDeliver(message, eventId);
    }
}
