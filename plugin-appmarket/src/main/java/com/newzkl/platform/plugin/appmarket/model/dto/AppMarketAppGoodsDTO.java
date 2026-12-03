package com.newzkl.platform.plugin.appmarket.model.dto;

import lombok.Data;

/**
 * 应用商品关系
 *
 * @author noah
 */
@Data
public class AppMarketAppGoodsDTO {

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 商品ID
     * @ext storegoods 主键
     */
    private Long goodsId;
}
