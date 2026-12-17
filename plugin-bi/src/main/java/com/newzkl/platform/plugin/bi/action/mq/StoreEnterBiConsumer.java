package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.enums.BiParticipantType;
import com.newzkl.platform.plugin.bi.model.event.BiStoreEnterEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 门店创建消费者
 *
 * <p>消费 {@code store:enter}, 计入数字底座「接入经营主体」门店主体:
 * ParticipantTypeDO.participantCount+1。client 固定 ADMIN。</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.STORE_ENTER_BI_MESSAGE, tag = MQ.Tag.STORE_ENTER)
public class StoreEnterBiConsumer extends AbstractMessageMQPushConsumer<BiStoreEnterEvent> {

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiStoreEnterEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        log.info("BI 门店创建消费, storeId: {}", message.getStoreId());
        adminEventDomain.onParticipantEnter(BiParticipantType.STORE, message.getStoreId(), message.getOccurredAt(), eventId);
    }
}
