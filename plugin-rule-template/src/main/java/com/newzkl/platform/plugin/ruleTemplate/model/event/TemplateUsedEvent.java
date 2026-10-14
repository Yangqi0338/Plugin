package com.newzkl.platform.plugin.ruleTemplate.model.event;

/**
 * 模板使用业务节点事件。
 *
 * @param templateId 实际发布的模板标识
 */
public record TemplateUsedEvent(Long templateId) {
}

