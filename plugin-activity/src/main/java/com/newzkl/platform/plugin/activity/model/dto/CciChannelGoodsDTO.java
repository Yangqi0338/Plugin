package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;

/**
 * CCI 分销活动选品行 (渠道商已选 SPU)
 *
 * <p>选品弹窗展示行, 落活动商品时携 goodsId/spuId/skuId/channelId</p>
 *
 * @author noah
 */
@Data
public class CciChannelGoodsDTO {

    /**
     * 铺货表 SPU 行 ID
     * @ext biz-store store_goods 主键, 渠道商维度铺货行
     */
    private Long goodsId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * SKU ID
     * @ext SPU 级选品行可为空
     */
    private Long skuId;

    /**
     * 商品名称
     */
    private String spuName;

    /**
     * 商品主图
     */
    private String spuImg;

    /**
     * 销售价
     */
    private Money sellPrice;

    /**
     * SPU 上下架状态
     */
    private SpuEnum.State spuState;

    /**
     * 是否已在该活动
     * @ext true 时弹窗禁选, 防重复添加
     */
    private Boolean inActivity;
}
