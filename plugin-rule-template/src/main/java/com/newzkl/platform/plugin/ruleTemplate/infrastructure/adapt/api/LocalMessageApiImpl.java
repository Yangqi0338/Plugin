package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateCreatedEvent;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateUsedEvent;
import org.springframework.stereotype.Component;

/**
 * 模板本地消息出口实现。
 */
@Component
public class LocalMessageApiImpl implements LocalMessageApi {

    /**
     * {@inheritDoc}
     */
    @Override
    public void publishTemplateCreated(TemplateCreatedEvent event) {
        MQUtil.send(MQ.Tag.STORE_STYLE_TEMPLATE_CREATE, event);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void publishTemplateUsed(TemplateUsedEvent event) {
        MQUtil.send(MQ.Tag.STORE_STYLE_TEMPLATE_USE, event);
    }
}

