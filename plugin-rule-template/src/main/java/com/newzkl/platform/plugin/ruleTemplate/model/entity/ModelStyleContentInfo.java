package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import lombok.Data;

/**
 * 源门店样式内容信息
 */
@Data
public class ModelStyleContentInfo {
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
    private Integer type;
    /**
     * 状态
     */
    private CommonEnum.YesOrNo state;
    /**
     * 样式内容
     */
    private String styleContent;
    /**
     * 商品id集合
     */
    private String goodsIdListStr;
    /**
     * 预览图
     */
    private String previewImage;
    /**
     * 是否为样板店样式
     */
    private CommonEnum.YesOrNo isModelShop;
}