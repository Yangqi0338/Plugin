package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeConfigDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

/**
 * 应用类型基础配置仓储
 *
 * @author noah
 */
public interface AppMarketTypeConfigRepository {

    /**
     * 按应用类型查询基础配置
     *
     * @param appType 应用类型
     * @return 基础配置, 未配置返回 null
     */
    AppMarketTypeConfigDTO getByAppType(AppMarketEnum.AppType appType);

    /**
     * 新增基础配置
     *
     * @param config 基础配置
     * @return 新记录主键
     */
    Long save(AppMarketTypeConfigDTO config);

    /**
     * 更新基础配置
     *
     * @param config 基础配置
     * @return 影响行数
     */
    int update(AppMarketTypeConfigDTO config);
}
