package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 应用市场应用创建命令
 *
 * @author noah
 */
@Data
public class AppMarketAppCreateCommand {

    /**
     * 应用类型编码
     */
    @NotNull(message = "应用类型不能为空")
    private Integer appType;

    /**
     * 应用名称
     */
    @NotBlank(message = "应用名称不能为空")
    private String name;

    /**
     * 应用说明, 可空
     */
    private String description;

    /**
     * 状态编码, 为空默认启用
     */
    private Integer status;

    /**
     * 生效时间
     */
    @NotNull(message = "生效时间不能为空")
    private LocalDateTime effectiveTime;

    /**
     * 应用详细配置
     */
    private AppMarketAppDetailConfig detailConfig;
}
