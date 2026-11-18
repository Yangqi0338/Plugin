package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.bi.domain.service.SpuTagMetricEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiRefundStateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 售后单事件消费者: 维护统计标签事实的售后状态
 *
 * <p>创建事件置售后中, 关闭事件清除; 其余状态迁移无需处理。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.REFUND_STATE_BI_MESSAGE, tag = MQ.Tag.REFUND_STATE_EVENT)
public class RefundStateBiConsumer extends AbstractMessageMQPushConsumer<BiRefundStateEvent> {

    private final SpuTagMetricEventDomain spuTagMetricEventDomain;

    @Override
    public void remoteProcess(BiRefundStateEvent message, Map<String, Object> extMap) {
        if (message == null) {
            return;
        }
        if (message.getSourceState() == null) {
            spuTagMetricEventDomain.onRefundState(message, false);
        } else if (RefundEnum.State.CLOSE == message.getNewState()) {
            spuTagMetricEventDomain.onRefundState(message, true);
        }
    }
}
