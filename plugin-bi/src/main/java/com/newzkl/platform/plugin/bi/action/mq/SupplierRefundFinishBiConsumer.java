package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiRefundFinishEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 售后结束消费者
 *
 * <p>消费 {@code order:refund:finish}: 售后单进入终态(已完成/已拒绝/已关闭) → 该供应商「售后单数量」-1。
 * 生产端只在终态投递, 消费侧不判状态、只做 -1</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_REFUND_FINISH_BI_MESSAGE, tag = MQ.Tag.ORDER_REFUND_FINISH)
public class SupplierRefundFinishBiConsumer extends AbstractMessageMQPushConsumer<BiRefundFinishEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiRefundFinishEvent message, Map<String, Object> extMap) {
        log.info("[BI] 售后结束消费, supplierId: {}, refundId: {}, refundState: {}",
                message.getSupplierId(), message.getRefundId(), message.getRefundState());
        supplierEventDomain.onRefundFinish(message.getSupplierId(), message.getRefundId(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
