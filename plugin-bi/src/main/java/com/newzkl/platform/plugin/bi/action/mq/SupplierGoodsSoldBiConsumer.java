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
 * 供货商品售出消费者
 *
 * <p>消费 {@code order:supply:sold}: 订单全部支付成功 → 该供应商该商品销量/销售额 +。
 * 生产端已按"供应商 × SPU"投影, 消费侧只做累加</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SUPPLY_SOLD_BI_MESSAGE, tag = MQ.Tag.ORDER_SUPPLY_SOLD)
public class SupplierGoodsSoldBiConsumer extends AbstractMessageMQPushConsumer<BiSupplyGoodsSoldEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSupplyGoodsSoldEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供货商品售出消费, orderId: {}, supplierId: {}, spuId: {}, count: {}, salesCent: {}",
                message.getOrderId(), message.getSupplierId(), message.getSpuId(), message.getCount(),
                message.getSalesCent());
        supplierEventDomain.onGoodsSold(message.getSupplierId(), message.getSpuId(), message.getOrderId(),
                message.getCount(), message.getSalesCent(), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}
