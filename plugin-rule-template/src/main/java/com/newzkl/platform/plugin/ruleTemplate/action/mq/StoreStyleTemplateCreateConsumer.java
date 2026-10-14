package com.newzkl.platform.plugin.ruleTemplate.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateCreatedEvent;
import lombok.RequiredArgsConstructor;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;

import java.util.Map;

/**
 * 消费模板创建统计消息。
 */
@MQConsumer(consumerGroup = MQ.Tag.STORE_STYLE_TEMPLATE_CREATE_MESSAGE, tag = MQ.Tag.STORE_STYLE_TEMPLATE_CREATE)
@RequiredArgsConstructor
public class StoreStyleTemplateCreateConsumer extends AbstractMessageMQPushConsumer<TemplateCreatedEvent> {

    private final StoreStyleTemplateRepository templateRepository;

    /**
     * 处理模板创建产生的统计增量。
     *
     * @param event 统计消息
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(TemplateCreatedEvent event, Map<String, Object> extMap) {
        if (event == null || event.templateId() == null) {
            return;
        }
        if (event.sourceTemplateId() != null
                && event.type() == StoreStyleTemplateEnum.Type.REFERENCE) {
            templateRepository.incrementNum(event.sourceTemplateId(), 1, 0);
        }
    }
}

