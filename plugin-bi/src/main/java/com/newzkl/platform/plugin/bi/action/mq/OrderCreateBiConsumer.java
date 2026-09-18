package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiOrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 订单创建(下单)消费者
 *
 * <p>消费 {@code ORDER_CREATE}(非已支付, 下单即 +1), 写 OverviewDO(实时概况 GMV/订单数)。</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_CREATE_BI_MESSAGE, tag = MQ.Tag.ORDER_CREATE)
public class OrderCreateBiConsumer extends AbstractMessageMQPushConsumer<BiOrderCreatedEvent> {

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiOrderCreatedEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        log.info("BI 订单创建(下单)消费, orderId: {}", message.getOrderId());

        adminEventDomain.onOrderCreated(AccountEnum.Client.ADMIN, message.getOrderId(), message.getAmount(),
                message.getOccurredAt(), eventId);
    }
}