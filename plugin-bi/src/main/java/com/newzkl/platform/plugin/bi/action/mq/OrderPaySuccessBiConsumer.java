package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.GoodsSalesEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SpuTagMetricEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 订单支付成功消费者: 供应商交易/商品销售/买家 UV + 门店经营数据流下单支付增量 (同消费组内 fan-out)
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.ORDER_PAY_SUCCESS_BI_MESSAGE, tag = MQ.Tag.ORDER_PAY_SUCCESS)
public class OrderPaySuccessBiConsumer extends AbstractMessageMQPushConsumer<BiOrderGoodsSoldEvent> {

    private final SupplierEventDomain supplierEventDomain;

    private final SpuTagMetricEventDomain spuTagMetricEventDomain;

    private final GoodsSalesEventDomain goodsSalesEventDomain;

    private final StoreFlowEventDomain storeFlowEventDomain;

    @Override
    public void remoteProcess(BiOrderGoodsSoldEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        goodsSalesEventDomain.onOrderGoodsSold(message, eventId);
        supplierEventDomain.onOrderPaySuccess(message, eventId);
        spuTagMetricEventDomain.onOrderPaid(message);
        storeFlowEventDomain.onOrderPay(message, eventId);
    }
}
