package com.newzkl.platform.plugin.ruleTemplate.model.event;

import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;

/**
 * 模板创建业务节点事件。
 *
 * @param templateId 新模板标识
 * @param sourceTemplateId 创建时引用的源模板标识，空表示空模板创建
 * @param type 新模板类型
 */
public record TemplateCreatedEvent(Long templateId, Long sourceTemplateId,
                                   StoreStyleTemplateEnum.Type type) {
}

