package com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api;

/**
 * 门店与已发布样式的绑定信息
 *
 * @param id 门店主键
 * @param styleCode 门店绑定的已发布样式编码
 */
public record StoreBinding(Long id, String styleCode) {
}
