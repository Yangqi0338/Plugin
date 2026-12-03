package com.newzkl.platform.plugin.appmarket.action.cmd;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 奖励发放规则模板删除命令
 *
 * @author noah
 */
@Data
public class AppMarketRewardRuleTemplateDeleteCommand {

    /**
     * 模板ID
     */
    @NotNull(message = "模板ID不能为空")
    private Long id;
}
