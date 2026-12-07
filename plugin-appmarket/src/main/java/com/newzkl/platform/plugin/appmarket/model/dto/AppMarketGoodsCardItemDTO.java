package com.newzkl.platform.plugin.appmarket.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品卡查询项
 *
 * <p>应用 × 铺货 SPU 行的唯一组合; 同一商品被多个应用选中时按多条查询项各自返回</p>
 *
 * @author noah
 */
@Data
public class AppMarketGoodsCardItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 应用ID
     * @ext 卡片所属应用活动, 决定角标配置与下单来源
     */
    @NotNull(message = "应用ID不能为空")
    private Long appId;

    /**
     * 铺货 SPU 行 ID
     * @ext store_goods 主键
     */
    @NotNull(message = "商品ID不能为空")
    private Long goodsId;
}
