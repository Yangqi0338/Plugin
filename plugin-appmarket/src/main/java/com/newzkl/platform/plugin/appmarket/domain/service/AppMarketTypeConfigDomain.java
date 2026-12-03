package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketTypeDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.util.List;

/**
 * 应用类型基础配置领域服务
 *
 * @author noah
 */
public interface AppMarketTypeConfigDomain {

    /**
     * 查询全部应用类型及其基础配置
     *
     * @return 应用类型列表, 未配置的类型基础配置为空
     */
    List<AppMarketTypeDTO> typeList();

    /**
     * 查询类型基础配置
     *
     * @param appType 应用类型
     * @return 基础配置, 未配置返回 null
     */
    AppMarketBaseConfig baseConfig(AppMarketEnum.AppType appType);

    /**
     * 按编码查询类型基础配置
     *
     * @param appTypeCode 应用类型编码
     * @return 基础配置, 未配置返回 null
     */
    AppMarketBaseConfig baseConfig(Integer appTypeCode);

    /**
     * 保存类型基础配置
     *
     * @param appTypeCode 应用类型编码
     * @param baseConfig  基础配置
     */
    void saveBaseConfig(Integer appTypeCode, AppMarketBaseConfig baseConfig);
}
