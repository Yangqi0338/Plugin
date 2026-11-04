package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 结算完成消费者: 供应商结算宽表 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SETTLE_DONE_BI_MESSAGE, tag = MQ.Tag.ORDER_SETTLE_DONE)
public class SupplierSettlementBiConsumer extends AbstractMessageMQPushConsumer<BiSettleDoneEvent> {

    private final SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSettleDoneEvent message, Map<String, Object> extMap) {
        supplierEventDomain.onSettlement(message, BiMessageExtUtils.eventId(extMap));
    }
}
