package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.AppPageEnum;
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
    private StoreStyleEnum.PageType type;

    /**
     * 展示类型
     */
    private AppPageEnum.ShowType showType;

    /**
     * 展示地址(图片/视频链接, TEXT 时为空)
     */
    private String showUrl;

    /**
     * 关联门店样式code
     */
    private String styleCode;

    /**
     * 门店样式
     */
    @JsonUnwrapped
    private StoreStyleDTO style;
}
