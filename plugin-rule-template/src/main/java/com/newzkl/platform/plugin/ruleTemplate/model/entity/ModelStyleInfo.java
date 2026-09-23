package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import lombok.Data;

/**
 * 源门店样式基本信息
 */
@Data
public class ModelStyleInfo {
    /**
     * 渠道商ID
     */
    private Long channelId;
    /**
     * 样式编码
     */
    private String styleCode;
    /**
     * 样式名称
     */
    private String styleName;
}