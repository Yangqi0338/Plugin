package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.VideoMaterialEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiVideoMaterialCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 业务素材新增 BI 消费者
 */
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.MATERIAL_CREATE_BI_MESSAGE,
        tag = MQ.Tag.MATERIAL_CREATE_EVENT)
public class VideoMaterialCreatedBiConsumer extends AbstractMessageMQPushConsumer<BiVideoMaterialCreatedEvent> {

    private final VideoMaterialEventDomain eventDomain;

    @Override
    public void remoteProcess(BiVideoMaterialCreatedEvent message, Map<String, Object> extMap) {
        eventDomain.onMaterialCreated(message, BiMessageExtUtils.eventId(extMap));
    }
}
