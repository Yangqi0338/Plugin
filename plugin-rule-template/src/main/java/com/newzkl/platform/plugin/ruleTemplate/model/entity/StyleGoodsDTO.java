package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 样式商品清单条目
 *
 * <p>统一表达装修页面上的商品: 应用ID 为空表示普通商品组件商品, 非空表示应用市场活动卡片;
 * 同一商品可同时以普通与多个应用条目并存, 商品清单由全部条目的铺货行ID去重派生</p>
 *
 * @author noah
 */
@Data
public class StyleGoodsDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 铺货 SPU 行 ID
     */
    @NotNull(message = "商品ID不能为空")
    private Long goodsId;

    /**
     * 应用ID
     * @ext 可空: 空=普通商品, 非空=应用市场活动卡片所属应用
     */
    private Long appId;
}
