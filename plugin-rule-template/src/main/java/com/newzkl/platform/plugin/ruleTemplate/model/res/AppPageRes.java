package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 小程序页面路由出参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppPageRes extends BaseRes {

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
