package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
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
    private String styleCode;

    /**
     * 样式名称
     */
    private String name;

    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;
}
