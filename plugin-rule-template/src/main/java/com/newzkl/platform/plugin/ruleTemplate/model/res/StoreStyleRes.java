package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门店样式领域对象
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
     * 状态：0 禁用,1 启用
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
     * 样板店ID
     */
    private Long modelShopId;

    /**
     * 样板店名称
     */
    private String modelShopName;

}