package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.VideoMaterialEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiVideoReferenceCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 渠道视频引用新增 BI 消费者
 */
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.VIDEO_REFERENCE_CREATE_BI_MESSAGE, tag = MQ.Tag.VIDEO_REFERENCE_CREATE_EVENT)
public class VideoReferenceCreatedBiConsumer extends AbstractMessageMQPushConsumer<BiVideoReferenceCreatedEvent> {

    private final VideoMaterialEventDomain eventDomain;

    @Override
    public void remoteProcess(BiVideoReferenceCreatedEvent message, Map<String, Object> extMap) {
        eventDomain.onVideoReferenceCreated(message, BiMessageExtUtils.eventId(extMap));
    }
}
