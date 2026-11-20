package com.newzkl.platform.plugin.notification.dynamic.model.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 动态类型开关切换入参
 *
 * @author noah
 */
@Data
public class DynamicConfigToggleReq {

    /**
     * 动态类型编码
     */
    @NotNull(message = "动态类型编码不能为空")
    private Integer typeCode;

    /**
     * 目标状态
     */
    @NotNull(message = "开关状态不能为空")
    private Boolean enabled;
}
