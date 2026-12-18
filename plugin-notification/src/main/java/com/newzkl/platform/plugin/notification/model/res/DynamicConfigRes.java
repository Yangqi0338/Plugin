package com.newzkl.platform.plugin.notification.model.res;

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
     *
     * <p>取值见 {@link com.newzkl.platform.plugin.notification.model.enums.DynamicEnum.Type},
     * 编码分段: 1xx 上链场景, 2xx 核验场景, 3xx AI 场景</p>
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
