package com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository;

import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicConfigDO;

import java.util.List;

/**
 * 动态类型开关配置仓储
 *
 * @author noah
 */
public interface DynamicConfigRepository {

    /**
     * 类型是否启用
     *
     * @param typeCode 动态类型编码
     * @return 配置行不存在默认启用, 存在按配置
     */
    boolean isEnabled(Integer typeCode);

    /**
     * 查全部配置行
     *
     * @return 配置行集合
     */
    List<DynamicConfigDO> listAll();

    /**
     * 切换类型开关, 幂等 upsert
     *
     * @param typeCode 动态类型编码
     * @param enabled  是否启用
     */
    void toggle(String typeCode, boolean enabled);
}
