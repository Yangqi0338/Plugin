package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 应用活动更新命令
 *
 * @author noah
 */
@Data
public class AppMarketActivityUpdateCommand {

    /**
     * 活动ID
     */
    @NotNull(message = "活动ID不能为空")
    private Long id;

    /**
     * 应用类型编码, 传入时必须与原值一致
     */
    private Integer appType;

    /**
     * 活动名称
     */
    @NotBlank(message = "活动名称不能为空")
    private String name;

    /**
     * 状态编码, 为空沿用原状态
     */
    private Integer status;

    /**
     * 通用详细配置, 整体替换
     */
    private AppMarketActivityConfig detailConfig;
}
