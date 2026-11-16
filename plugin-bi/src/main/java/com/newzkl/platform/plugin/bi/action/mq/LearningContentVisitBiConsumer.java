package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.LearningVisitEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiLearningContentVisitEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 学习内容访问消费者: 学习 PV/UV 宽表 + UV 首次命中热度累加 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.LEARNING_CONTENT_VISIT_EVENT_BI_MESSAGE, tag = MQ.Tag.LEARNING_CONTENT_VISIT_EVENT)
public class LearningContentVisitBiConsumer extends AbstractMessageMQPushConsumer<BiLearningContentVisitEvent> {

    private final LearningVisitEventDomain learningVisitEventDomain;

    @Override
    public void remoteProcess(BiLearningContentVisitEvent message, Map<String, Object> extMap) {
        learningVisitEventDomain.onVisit(message.getCourseId(), message.getAccountId(), message.getVisitTime(),
                BiMessageExtUtils.eventId(extMap));
    }
}
