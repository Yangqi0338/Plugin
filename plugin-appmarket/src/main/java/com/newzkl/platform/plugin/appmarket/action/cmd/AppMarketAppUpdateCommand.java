package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 应用市场应用更新命令
 *
 * @author noah
 */
@Data
public class AppMarketAppUpdateCommand {

    /**
     * 应用ID
     */
    @NotNull(message = "应用ID不能为空")
    private Long id;

    /**
     * 应用类型编码, 传入时必须与原值一致
     */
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
     * 状态编码, 为空沿用原状态
     */
    private Integer status;

    /**
     * 生效时间
     */
    @NotNull(message = "生效时间不能为空")
    private LocalDateTime effectiveTime;

    /**
     * 应用详细配置, 整体替换
     */
    private AppMarketAppDetailConfig detailConfig;
}
