package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SpuTagMetricEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 退款成功消费者: 平台本月退款金额 + 供应商交易/商品销售退款
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_REFUND_SUCCESS_BI_MESSAGE, tag = MQ.Tag.ORDER_REFUND_SUCCESS)
public class OrderRefundSuccessBiConsumer extends AbstractMessageMQPushConsumer<BiRefundPassEvent> {

    private final AdminEventDomain adminEventDomain;

    private final SupplierEventDomain supplierEventDomain;

    private final SpuTagMetricEventDomain spuTagMetricEventDomain;

    @Override
    public void remoteProcess(BiRefundPassEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        adminEventDomain.onRefundPass(AccountEnum.Client.ADMIN, message.getId(), message.getOrderId(),
                message.getRefundAmount(), message.getOrderType(), message.getOccurredAt(), eventId);
        supplierEventDomain.onOrderRefundSuccess(message, eventId);
        spuTagMetricEventDomain.onRefundPass(message);
    }
}
