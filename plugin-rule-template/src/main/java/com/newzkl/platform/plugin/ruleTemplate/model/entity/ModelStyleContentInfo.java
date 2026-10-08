package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import lombok.Data;

import java.util.List;

/**
 * 源门店样式内容信息
 */
@Data
public class ModelStyleContentInfo {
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
     * 样式内容
     */
    private String styleContent;
    /**
     * 商品id
     */
    private List<Long> goodsIdList;
    /**
     * 预览图
     */
    private String previewImage;
}