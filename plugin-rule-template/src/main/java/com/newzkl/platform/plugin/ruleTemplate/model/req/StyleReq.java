package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleActivityGoodsDTO;
import lombok.Data;
import jakarta.validation.constraints.Size;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 门店样式新增入参
 */
@Data
public class StyleReq {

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
     * 商品id集合
     */
    private List<Long> goodsIdList;

    /**
     * 应用级卡片上下文
     * @ext 可空; 携带时以其 goodsId 去重集合作为商品清单
     */
    private List<StyleActivityGoodsDTO> activityGoodsList;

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
    /**
     * 所属模板 编码
     */
    private String templateCode;
}

