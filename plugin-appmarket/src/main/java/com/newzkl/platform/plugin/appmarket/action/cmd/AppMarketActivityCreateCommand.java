package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 应用活动创建命令
 *
 * @author noah
 */
@Data
public class AppMarketActivityCreateCommand {

    /**
     * 应用类型编码
     */
    @NotNull(message = "应用类型不能为空")
    private Integer appType;

    /**
     * 活动名称
     */
    @NotBlank(message = "活动名称不能为空")
    private String name;

    /**
     * 状态编码, 为空默认启用
     */
    private Integer status;

    /**
     * 通用详细配置
     */
    private AppMarketActivityConfig detailConfig;
}
