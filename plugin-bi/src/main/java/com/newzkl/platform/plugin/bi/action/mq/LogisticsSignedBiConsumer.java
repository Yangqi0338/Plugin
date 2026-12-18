package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiLogisticsSignedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 订单物流签收消费者: 门店经营数据流履约签收增量
 *
 * <p>一个运单号一条消息, 重复投递由 eventId 幂等兜底, 本类透传不判重</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_LOGISTICS_SIGNED_BI_MESSAGE, tag = MQ.Tag.ORDER_LOGISTICS_SIGNED)
public class LogisticsSignedBiConsumer extends AbstractMessageMQPushConsumer<BiLogisticsSignedEvent> {

    private final StoreFlowEventDomain storeFlowEventDomain;

    @Override
    public void remoteProcess(BiLogisticsSignedEvent message, Map<String, Object> extMap) {
        storeFlowEventDomain.onSigned(message, BiMessageExtUtils.eventId(extMap));
    }
}
