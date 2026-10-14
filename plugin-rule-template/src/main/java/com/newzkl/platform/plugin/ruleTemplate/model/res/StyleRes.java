package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.util.List;

/**
 * 门店样式出参
 */
@Data
public class StyleRes extends BaseRes {

    /**
     * 样式code
     */
    private String code;

    /**
     * 样式名称
     */
    private String name;

    /**
     * 主色
     */
    private String essentialColour;

    /**
     * 辅色
     */
    private String auxiliaryColor;

    /**
     * 页面类型，HOME_PAGE 表示首页
     */
    private StoreStyleEnum.PageType pageType;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private List<Long> goodsIdList;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 是否为模板默认首页样式
     */
    private CommonEnum.YesOrNo isHome;
}

