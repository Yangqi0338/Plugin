package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 奖励发放规则模板更新命令
 *
 * @author noah
 */
@Data
public class AppMarketRewardRuleTemplateUpdateCommand {

    /**
     * 模板ID
     */
    @NotNull(message = "模板ID不能为空")
    private Long id;

    /**
     * 模板名称
     */
    @NotBlank(message = "模板名称不能为空")
    private String name;

    /**
     * 奖励发放规则配置
     */
    @NotNull(message = "规则配置不能为空")
    private AppMarketRewardRuleTemplateConfig config;
}
