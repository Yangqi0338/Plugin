package com.newzkl.platform.plugin.ruleTemplate.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateUsedEvent;
import lombok.RequiredArgsConstructor;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;

import java.util.Map;

/**
 * 消费模板使用统计消息。
 */
@MQConsumer(consumerGroup = MQ.Tag.STORE_STYLE_TEMPLATE_USE_MESSAGE, tag = MQ.Tag.STORE_STYLE_TEMPLATE_USE)
@RequiredArgsConstructor
public class StoreStyleTemplateUseConsumer extends AbstractMessageMQPushConsumer<TemplateUsedEvent> {

    private final StoreStyleTemplateRepository templateRepository;

    /**
     * 处理模板使用产生的统计增量。
     *
     * @param event 统计消息
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(TemplateUsedEvent event, Map<String, Object> extMap) {
        if (event == null || event.templateId() == null) {
            return;
        }
        templateRepository.incrementNum(event.templateId(), 0, 1);
    }
}

