package com.newzkl.platform.plugin.appmarket.model.dto;

import lombok.Data;

/**
 * 奖励发放规则模板
 *
 * @author noah
 */
@Data
public class AppMarketRewardRuleTemplateDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 奖励发放规则配置
     */
    private AppMarketRewardRuleTemplateConfig config;
}
