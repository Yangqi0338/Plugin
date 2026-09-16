package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiRefundApplyEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 发起售后申请消费者
 *
 * <p>消费 {@code order:refund:apply}: 买家/渠道商提交售后单 → 该供应商「售后单数量」+1。
 * 归属账号由生产方随负载携带, 消费侧不反查订单域</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_REFUND_APPLY_BI_MESSAGE, tag = MQ.Tag.ORDER_REFUND_APPLY)
public class SupplierRefundApplyBiConsumer extends AbstractMessageMQPushConsumer<BiRefundApplyEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiRefundApplyEvent message, Map<String, Object> extMap) {
        log.info("[BI] 发起售后申请消费, supplierId: {}, refundId: {}",
                message.getSupplierId(), message.getRefundId());
        supplierEventDomain.onRefundApply(message.getSupplierId(), message.getRefundId(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
