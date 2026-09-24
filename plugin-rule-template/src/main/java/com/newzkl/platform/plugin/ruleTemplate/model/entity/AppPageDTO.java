package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 小程序页面路由领域对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppPageDTO extends BaseDTO {

    /**
     * 页面名称
     */
    private String name;

    /**
     * 前端路由
     */
    private String frontRoute;

    /**
     * 后端路由
     */
    private String backRoute;

    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;
}
