package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleGoodsDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 门店样式新增入参
 */
@Data
public class StyleUpdateReq {

    /**
     * 编码
     */
    @NotNull
    private String code;

    /**
     * 样式名称
     */
    @NotNull
    @Size(max = 20)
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
     * 样式内容
     */
    private String styleContent;

    /**
     * 统一商品清单
     * @ext 可空; 携带时全量替换并按 (appId, goodsId) 去重, 空列表表示清空; 未携带保持原值
     */
    @Valid
    private List<StyleGoodsDTO> goodsList;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;
}

