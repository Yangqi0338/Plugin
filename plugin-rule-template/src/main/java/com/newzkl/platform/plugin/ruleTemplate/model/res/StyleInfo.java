package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模板内样式简要信息
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StyleInfo extends BaseInfo {

    /**
     * 样式编码
     */
    private String code;

    /**
     * 样式名称
     */
    private String name;

    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;

    /**
     * 是否为模板首页样式
     */
    private CommonEnum.YesOrNo isHome;
}

