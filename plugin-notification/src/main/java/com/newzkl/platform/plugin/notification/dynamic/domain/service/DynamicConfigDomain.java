package com.newzkl.platform.plugin.notification.dynamic.domain.service;

import com.newzkl.platform.plugin.notification.dynamic.model.res.DynamicConfigRes;

import java.util.List;

/**
 * 动态类型开关配置域
 *
 * @author noah
 */
public interface DynamicConfigDomain {

    /**
     * 全部类型开关配置
     *
     * @return 全枚举类型集合, 未配置的类型展示默认启用
     */
    List<DynamicConfigRes> list();

    /**
     * 切换类型开关
     *
     * <p>幂等 upsert, 写库后即时生效(查询侧直查无缓存)</p>
     *
     * @param typeCode 动态类型编码
     * @param enabled  是否启用
     */
    void toggle(Integer typeCode, boolean enabled);
}
