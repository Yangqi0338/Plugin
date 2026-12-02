package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

/**
 * 应用类型展示对象
 *
 * @author noah
 */
@Data
public class AppMarketTypeDTO {

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 基础配置
     */
    private AppMarketBaseConfig baseConfig;

    /**
     * 应用类型名称
     *
     * @return 类型名称, 类型为空时返回 null
     */
    public String getAppTypeName() {
        return appType == null ? null : appType.getValue();
    }
}
