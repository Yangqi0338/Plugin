package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 订单商品售出消费者
 *
 * <p>消费 {@code order:goods:sold}: 订单全部支付成功 → 逐 SKU 行落商品销售宽表, 并按负载里的供应商去重
 * 派生"该供应商本月供货订单 +1"。生产端只投整单一条消息、不做聚合, 归集全在本消费组内完成</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_GOODS_SOLD_BI_MESSAGE, tag = MQ.Tag.ORDER_GOODS_SOLD)
public class OrderGoodsSoldBiConsumer extends AbstractMessageMQPushConsumer<BiOrderGoodsSoldEvent> {

    @Autowired
    private GoodsSalesEventDomain goodsSalesEventDomain;

    @Override
    public void remoteProcess(BiOrderGoodsSoldEvent message, Map<String, Object> extMap) {
        log.info("[BI] 订单商品售出消费, orderId: {}, channelId: {}, itemCount: {}",
                message.getOrderId(), message.getChannelId(),
                message.getOrderItemList() == null ? 0 : message.getOrderItemList().size());
        goodsSalesEventDomain.onOrderGoodsSold(message, BiMessageExtUtils.eventId(extMap));
    }
}