package com.newzkl.platform.plugin.notification.dynamic.model.res;

import lombok.Data;

/**
 * 动态类型开关配置
 *
 * @author noah
 */
@Data
public class DynamicConfigRes {

    /**
     * 动态类型编码
     */
    private Integer typeCode;

    /**
     * 类型名
     */
    private String typeName;

    /**
     * 是否启用
     *
     * @ext 未配置的类型默认展示启用
     */
    private Boolean enabled;
}
