package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.enums.SupplierGoodsBehaviorType;
import com.newzkl.platform.plugin.bi.model.event.BiGoodsBehaviorEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 商品访问消费者: 流量 + 访客 UV */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.GOODS_VISIT_BI_MESSAGE, tag = MQ.Tag.GOODS_VISIT)
public class GoodsVisitBiConsumer extends AbstractMessageMQPushConsumer<BiGoodsBehaviorEvent> {

    private final SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiGoodsBehaviorEvent message, Map<String, Object> extMap) {
        message.setBehaviorType(SupplierGoodsBehaviorType.VISIT.getCodeStr());
        supplierEventDomain.onGoodsBehavior(message, BiMessageExtUtils.eventId(extMap));
    }
}
