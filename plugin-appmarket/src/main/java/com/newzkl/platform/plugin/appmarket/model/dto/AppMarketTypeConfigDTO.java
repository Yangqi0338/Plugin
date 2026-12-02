package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

/**
 * 应用类型基础配置持久化对象
 *
 * @author noah
 */
@Data
public class AppMarketTypeConfigDTO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 基础配置
     */
    private AppMarketBaseConfig baseConfig;
}
