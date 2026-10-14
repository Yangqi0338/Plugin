package com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api;

import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateCreatedEvent;
import com.newzkl.platform.plugin.ruleTemplate.model.event.TemplateUsedEvent;

/**
 * 模板领域本地消息出口，仅发布业务节点事件。
 */
public interface LocalMessageApi {

    /**
     * 发布模板创建节点。
     *
     * @param event 模板创建事件
     */
    void publishTemplateCreated(TemplateCreatedEvent event);

    /**
     * 发布模板使用节点。
     *
     * @param event 模板使用事件
     */
    void publishTemplateUsed(TemplateUsedEvent event);
}

