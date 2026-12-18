package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 结算完成消费者: 供应商结算宽表 + 门店经营数据流履约结算增量 (同消费组内 fan-out, 结算行逐门店落表)
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SETTLE_DONE_BI_MESSAGE, tag = MQ.Tag.ORDER_SETTLE_DONE)
public class SupplierSettlementBiConsumer extends AbstractMessageMQPushConsumer<BiSettleDoneEvent> {

    private final SupplierEventDomain supplierEventDomain;

    private final StoreFlowEventDomain storeFlowEventDomain;

    @Override
    public void remoteProcess(BiSettleDoneEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        supplierEventDomain.onSettlement(message, eventId);
        storeFlowEventDomain.onSettle(message, eventId);
    }
}
