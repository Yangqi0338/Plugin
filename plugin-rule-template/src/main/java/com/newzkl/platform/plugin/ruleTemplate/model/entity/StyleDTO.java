package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 门店样式领域对象
 *
 */
@Data
public class StyleDTO extends BaseDTO {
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
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 页面类型：HOME_PAGE首页
     */
    @NotNull
    private StoreStyleEnum.PageType pageType;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private List<Long> goodsIdList;

    /**
     * 应用级卡片上下文
     * @ext 应用 × 铺货行; 同一商品多应用时并存, 供 C 端按应用上下文查询商品卡
     */
    private List<StyleActivityGoodsDTO> activityGoodsList;

    /**
     * 商品spu id集合，由 goodsIdList 按样式所属渠道商映射得出
     */
    private List<Long> spuIdList;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 所属模板编码
     */
    private String templateCode;
}

