package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 应用类型基础配置保存命令
 *
 * @author noah
 */
@Data
public class AppMarketTypeConfigSaveCommand {

    /**
     * 应用类型编码
     */
    @NotNull(message = "应用类型不能为空")
    private Integer appType;

    /**
     * 基础配置
     */
    @NotNull(message = "基础配置不能为空")
    private AppMarketBaseConfig baseConfig;
}
