package com.newzkl.platform.plugin.ruleTemplate.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 小程序页面路由查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppPageQuery extends PageQuery {

    /**
     * 查询内容
     * @ext 匹配页面名称/前端路由/后端路由
     */
    private String searchContent;

    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;
}
