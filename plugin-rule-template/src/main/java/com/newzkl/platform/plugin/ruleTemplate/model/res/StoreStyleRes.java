package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.util.List;

/**
 * 门店样式出参
 */
@Data
public class StoreStyleRes extends BaseRes {

    /**
     * 样式code
     */
    private String styleCode;

    /**
     * 样式名称
     */
    private String styleName;

    /**
     * 主色
     */
    private String essentialColour;

    /**
     * 辅色
     */
    private String auxiliaryColor;

    /**
     * 描述
     */
    private String packageDescribe;

    /**
     * 类型：1 默认
     */
    private StoreStyleEnum.PageType type;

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
     * 页面路由id集合(app_page.id)
     */
    private List<Long> pageRouteIdList;

    /**
     * 页面样式code集合
     */
    private List<String> pageStyleCodeList;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 样板店ID
     */
    private Long modelShopId;

    /**
     * 样板店名称
     */
    private String modelShopName;

}
