package com.newzkl.platform.plugin.appmarket.model.dto;

import lombok.Data;

/**
 * 应用活动商品关系
 *
 * @author noah
 */
@Data
public class AppMarketActivityGoodsDTO {

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 活动商品ID
     * @ext storegoods 主键
     */
    private Long goodsId;
}
