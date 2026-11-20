package com.newzkl.platform.plugin.notification.dynamic.model.res;

import lombok.Data;

/**
 * 智能可信动态
 *
 * @author noah
 */
@Data
public class DynamicRes {

    /**
     * 动态类型
     *
     * @ext DynamicEnum.Type 编码, 前端按类型选图标
     */
    private Integer eventType;

    /**
     * 已渲染文案
     *
     * <p>模板占位符已在查询侧替换完成, 前端直接展示</p>
     */
    private String content;
}
