package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 奖励发放规则模板
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketRewardRuleTemplateDTO extends BaseDTO {

    /**
     * 模板名称
     */
    private String name;

    /**
     * 奖励发放规则配置
     */
    private AppMarketRewardRuleTemplateConfig config;
}
