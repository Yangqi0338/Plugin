package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 应用订单命中明细行
 *
 * @author noah
 */
@Data
public class AppMarketAppOrderItemDTO {

    /**
     * SKU 订单行主键
     */
    private Long skuOrderId;

    /**
     * 门店侧商品行主键
     * @ext store_goods 铺货行主键
     */
    private Long storeSpuId;

    /**
     * 商品 SPU 主键
     */
    private Long spuId;

    /**
     * 商品 SKU 主键
     */
    private Long skuId;

    /**
     * 购买件数
     */
    private Integer count;

    /**
     * 行货款金额
     */
    private Money goodsAmount;
}
