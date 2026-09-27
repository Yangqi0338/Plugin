package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSupplyGoodsSoldEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 供货商品退款消费者
 *
 * <p>消费 {@code order:supply:sold-refund}: 退款通过(售后成立) → 该供应商该商品销量/销售额 -。
 * 生产端只在退款通过时投递, 消费侧不判状态、只做负向累加</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SUPPLY_SOLD_REFUND_BI_MESSAGE, tag = MQ.Tag.ORDER_SUPPLY_SOLD_REFUND)
public class SupplierGoodsSoldRefundBiConsumer extends AbstractMessageMQPushConsumer<BiSupplyGoodsSoldEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSupplyGoodsSoldEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供货商品退款消费, refundId: {}, supplierId: {}, spuId: {}, count: {}, salesAmount: {}",
                message.getRefundId(), message.getSupplierId(), message.getSpuId(), message.getCount(),
                message.getSalesAmount());
        supplierEventDomain.onGoodsSoldRefund(message.getSupplierId(), message.getSpuId(), message.getRefundId(),
                message.getCount(), message.getSalesAmount(), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}
